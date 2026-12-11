package com.erp.online.accounting.journal.application;

import com.erp.online.accounting.journal.application.dto.JournalModels.*;
import com.erp.online.accounting.journal.domain.*;
import com.erp.online.accounting.journal.repository.*;

import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.util.*;
import static com.erp.online.accounting.journal.application.JournalAccess.Operation.*;
import static com.erp.online.accounting.journal.domain.RuleViolation.require;

@Service
@Validated
public class JournalService {
    private final JournalRepository journals;
    private final AccountingEventRepository events;
    private final JournalLedger ledger;
    private final JournalAccess access;
    private final JournalApprovalWorkflow workflow;
    private final JournalAudit audit;
    private final EntityManager em;
    private final Clock clock;

    public JournalService(JournalRepository journals, AccountingEventRepository events, JournalLedger ledger,
            JournalAccess access, JournalApprovalWorkflow workflow, JournalAudit audit, EntityManager em, Clock clock) {
        this.journals = journals;
        this.events = events;
        this.ledger = ledger;
        this.access = access;
        this.workflow = workflow;
        this.audit = audit;
        this.em = em;
        this.clock = clock;
    }

    private OffsetDateTime now() {
        return OffsetDateTime.now(clock);
    }

    private UUID trace(UUID value) {
        return value == null ? UUID.randomUUID() : value;
    }

    private void authorize(String actor, JournalAccess.Operation op, View view) {
        if (actor == null || actor.isBlank() || actor.length() > 100) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "認証済みユーザーが必要です。");
        }
        if (!access.allowed(actor, op, view)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "この操作の権限がありません。");
        }
    }

    private Journal lock(Long id, String version, String actor, JournalAccess.Operation op) {
        authorize(actor, op, null);
        Journal j = journals.findForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "仕訳がありません。"));

        j.checkVersion(version);
        authorize(actor, op, j.view());
        return j;
    }

    private View saved(Journal j) {
        // 明細トリガーによる版・承認状態の変更を含めて再取得する。
        journals.flush();
        em.refresh(j);
        return j.view();
    }
    
    /**
     * 仕訳をすべて取得する。
     * @param page ページ番号
     * @param size ページサイズ
     * @param actor 実行者ーザー名
     * @return 仕訳の概要のページビュー
     */
    @Transactional(readOnly = true)
    public PageView<Summary> findAll(int page, int size, String actor) {
        authorize(actor, READ, null);
        if (page < 0 || page > 1_000_000 || size < 1 || size > 100) {
            throw new IllegalArgumentException("ページ指定が範囲外です。");
        }

        var result = journals
                .findList(PageRequest.of(page, size, Sort.by(Sort.Order.desc("postingDate"), Sort.Order.desc("id"))));

        return new PageView<>(
                result.map(r -> new Summary(r.id(), r.journalNo(), r.documentDate(), r.postingDate(), r.description(),
                        r.accountingStatus().name(), r.approvalStatus().name(), r.financialRevision(),
                        r.sourceType().name(), r.debitTotal(), r.creditTotal())).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    /**
     * 指定されたIDの仕訳を検索します。
     * @param id 仕訳ID
     * @param actor 実行者
     * @return 仕訳のビュー
     */
    @Transactional(readOnly = true)
    public View findById(Long id, String actor) {
        authorize(actor, READ, null);

        Journal j = journals.findWithDetailsById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "仕訳がありません。"));

        var result = j.view();
        authorize(actor, READ, result);
        return result;
    }

    /**
     * 新しい仕訳の下書きを作成します。
     * @param draft 下書きデータ
     * @param actor 実行者
     * @param traceId トレースID
     * @return 作成された仕訳のビュー
     */
    @Transactional
    public View createDraft(@Valid Draft draft, String actor, UUID traceId) {
        authorize(actor, CREATE, null);
        JournalRules.validateDraft(draft);
        require(!journals.existsByJournalNo(draft.journalNo()), "DUPLICATE_NO", "仕訳番号が重複しています。");
        ledger.validatePeriod(draft.fiscalPeriodId(), draft.postingDate(), false);

        var j = Journal.create(draft, ledger.taxRates(draft), actor, now());

        authorize(actor, CREATE, j.view());

        journals.save(j);

        var result = saved(j);
        var trace = trace(traceId);

        workflow.transition("CREATE", null, result, actor, trace);

        audit.append(j.id(), "CREATE", actor, null, result, null, trace, null);

        return result;
    }

    /**
     * 既存の仕訳の下書きを更新します。
     * @param id 仕訳ID
     * @param request 更新リクエスト
     * @param actor 実行者
     * @return 更新された仕訳のビュー
     */
    @Transactional
    public View updateDraft(long id, @Valid Update request, String actor) {
        var j = lock(id, request.expectedVersion(), actor, EDIT);

        var befor = j.view();

        JournalRules.reason(request.reason());
        JournalRules.validateDraft(request.draft());

        ledger.validatePeriod(request.draft().fiscalPeriodId(), request.draft().postingDate(), false);

        j.replace(request.draft(), ledger.taxRates(request.draft()), actor, now());

        var after = saved(j);
        var trace = trace(request.traceId());
        workflow.transition("EDIT", befor, after, actor, trace);
        audit.append(j.id(), "EDIT", actor, null, after, null, trace, null);
        return after;
    }

    /**
     * 仕訳のシミュレーションを実行します。
     * @param id 仕訳ID
     * @param request シミュレーションリクエスト
     * @param actor 実行者
     * @return シミュレーション結果
     */
    @Transactional
    public Simulation simulate(long id, Action request, String actor) {
        var j = lock(id, request.expectedVersion(), actor, READ);
        var view = j.view();

        try {
            ledger.validatePosting(view);
            return new Simulation(view, List.of());
        } catch (RuleViolation error) {
            return new Simulation(view, List.of(new Issue(error.code(), error.getMessage())));
        }
    }

    /**
     * 仕訳を提出します。
     * @param id 仕訳ID
     * @param request 提出リクエスト
     * @param actor 実行者
     * @return 提出された仕訳のビュー
     */
    @Transactional
    public View submit(long id, @Valid Action request, String actor) {
        var j = lock(id, request.expectedVersion(), actor, SUBMIT);

        var before = j.view();
        ledger.validatePosting(before);
        j.submit(actor, now());
        return finish(j, "SUBMIT", before, request, actor);
    }

    /**
     * 仕訳を承認します。
     * @param id 仕訳ID
     * @param request 承認リクエスト
     * @param actor 実行者
     * @return 承認された仕訳のビュー
     */
    @Transactional
    public View approve(long id, @Valid Action request, String actor) {
        var j = lock(id, request.expectedVersion(), actor, APPROVE);
        var before = j.view();
        ledger.validatePosting(before);
        boolean administratorSelfApproval=j.isSelfApproval(actor) && access.allowed(actor, SELF_APPROVE, before);
        j.approve(actor, now(), administratorSelfApproval);
        return finish(j, "APPROVE", before, request, actor, administratorSelfApproval);
    }

    /**
     * 仕訳を取り下げます。
     * @param id 仕訳ID
     * @param request リクエスト
     * @param actor 実行者
     * @param traceId トレースID
     * @return 取り下げられた仕訳のビュー
     */
    @Transactional
    public View withdraw(long id, @Valid Action request, String actor) {
        JournalRules.reason(request.reason());
        var j = lock(id, request.expectedVersion(), actor, WITHDRAW);
        var before = j.view();
        j.withdraw(actor, now());
        return finish(j, "WITHDRAW", before, request, actor);
    }

    /**
     * 仕訳を却下します。
     * @param id 仕訳ID
     * @param request 却下リクエスト
     * @param actor 実行者
     * @param traceId トレースID
     * @return 却下された仕訳のビュー
     */
    @Transactional
    public View reject(long id, @Valid Action request, String actor) {
        JournalRules.reason(request.reason());
        var j = lock(id, request.expectedVersion(), actor, REJECT);
        var before = j.view();
        j.reject(actor, now());
        return finish(j, "REJECT", before, request, actor);
    }

    private View finish(Journal j, String action, View before, Action request, String actor) {
        return finish(j,action,before,request,actor,false);
    }

    private View finish(Journal j, String action, View before, Action request, String actor, boolean administratorSelfApproval) {
        var after = saved(j);
        var trace = trace(request.traceId());
        workflow.transition(action, before, after, actor, trace);
        audit.append(j.id(), action, actor, before, after, request.reason(), trace, null,
            Map.of("administratorSelfApproval",administratorSelfApproval));
        return after;
    }

    /**
     * 仕訳を転記要求します。
     * @param id 仕訳ID
     * @param request 転記要求リクエスト
     * @param actor 実行者
     * @return イベントビュー
     */
    @Transactional
    public EventView requestPosting(long id, @Valid PostRequest request, String actor) {
        authorize(actor, POST, null);

        var j = journals.findForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "仕訳がありません。"));

        authorize(actor, POST, j.view());

        var byKey = events.findByRequestKey(request.requestKey());
        if (byKey.isPresent()) {
            var e = byKey.get();
            require(e.sourceId().equals(id) && e.eventVersion() == j.revision(), "REQUEST_KEY_REUSE",
                    "別の伝票・版に同じ要求キーを使えません。");
            return e.view(); // 成功後の通信再送でも元の結果を返す
        }

        j.checkVersion(request.expectedVersion());
        j.requireApproved();

        workflow.verifyApproved(j.view());

        var same = events.findBySourceTypeAndSourceIdAndEventTypeAndEventVersion("JOURNAL", id, "POST", j.revision());

        if (same.isPresent())
            return same.get().view();

        var e = events
                .saveAndFlush(AccountingEvent.pending(j, request.requestKey(), trace(request.traceId()), actor, now()));

        audit.append(id, "POST_REQUEST", actor, null, e.view(), null, e.traceId(), e.id());

        return e.view();
    }

    @Transactional(readOnly = true)
    public EventView event(long eventId, String actor) {
        authorize(actor, READ, null);
        var e = events.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "イベントがありません。"));
        findById(e.sourceId(), actor);
        return e.view();
    }

    @Transactional
    public void authorizeRetry(long eventId, Action request, String actor) {
        authorize(actor, POST, null);
        var e = events.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "イベントがありません。"));

        var j = journals.findForUpdate(e.sourceId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "仕訳がありません。"));

        authorize(actor, POST, j.view());

        if (e.status() != AccountingEvent.Status.SUCCEEDED) {
            j.checkVersion(request.expectedVersion());
            j.requireApproved();
            require(e.eventVersion() == j.revision(), "STALE_EVENT", "変更後は新しい版の転記要求が必要です。");

            workflow.verifyApproved(j.view());
        }

        JournalRules.reason(request.reason());

        audit.append(j.id(), "RETRY_REQUEST", actor, null, e.view(), request.reason(), trace(request.traceId()),
                e.id());
    }

    @Transactional 
    public View reverse(long originalId, @Valid Reverse request, String actor) {
        authorize(actor, REVERSE, null);
        // 既存消込はapplock→仕訳を読む順序なので、ここも先にapplockを取得する。
        ledger.lockConsumption();

        var original = lock(originalId, request.expectedVersion(), actor, REVERSE);

        ledger.requireNotConsumed(originalId);

        var existing = journals.findByOriginalJournalId(originalId);

        if (existing.isPresent()) {
            authorize(actor, READ, existing.get().view());
            return existing.get().view();
        }

        ledger.validatePeriod(request.fiscalPeriodId(), request.postingDate(), true);

        var reversal = Journal.reversalOf(original, request, actor, now());

        authorize(actor, CREATE, reversal.view());

        journals.save(reversal);

        var result = saved(reversal);
        var trace = trace(request.traceId());

        workflow.transition("CREATE", null, result, actor, trace);

        audit.append(reversal.id(), "REVERSE_DRAFT", actor, original.view(), result, request.reason(), trace, null);
        return result;
    }

    @Transactional
    public View updateReversal(long id, @Valid Reverse request, String actor) {
        var j = lock(id, request.expectedVersion(), actor, REVERSE);

        var before = j.view();
        ledger.validatePeriod(request.fiscalPeriodId(), request.postingDate(), true);
        j.rescheduleReversal(request, actor, now());

        var after = saved(j);
        var trace = trace(request.traceId());
        workflow.transition("EDIT", before, after, actor, trace);
        audit.append(id, "EDIT_REVERSAL", actor, before, after, request.reason(), trace, null);
        return after;
    }

    @Transactional(readOnly = true)
    public View findReversal(long originalId, String actor) {
        findById(originalId, actor);

        var j = journals.findByOriginalJournalId(originalId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "逆仕訳はありません。"));

        var view = j.view();
        authorize(actor, READ, view);
        return view;
    }

}
