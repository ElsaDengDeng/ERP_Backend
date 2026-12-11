package com.erp.online.accounting.journal.application;

import org.springframework.stereotype.Service;

import com.erp.online.accounting.journal.application.dto.JournalModels.EventView;
import com.erp.online.accounting.journal.domain.*;
import com.erp.online.accounting.journal.repository.*;

import jakarta.persistence.EntityManager;

import org.springframework.transaction.annotation.*;
import java.time.*;

import static com.erp.online.accounting.journal.domain.RuleViolation.require;

@Service
public class JournalPostingTransactions {
    public record Attempt(long eventId, long journalId, long expectedLockVersion) {
    }

    private final JournalRepository journals;
    private final AccountingEventRepository events;
    private final JournalLedger ledger;
    private final JournalApprovalWorkflow workflow;
    private final JournalAccess access;
    private final JournalAudit audit;
    private final EntityManager em;
    private final Clock clock;

    public JournalPostingTransactions(JournalRepository journal, AccountingEventRepository events, JournalLedger ledger,
            JournalApprovalWorkflow workflow, JournalAccess access, JournalAudit audit, EntityManager em, Clock clock) {
        this.journals = journal;
        this.events = events;
        this.ledger = ledger;
        this.workflow = workflow;
        this.access = access;
        this.audit = audit;
        this.em = em;
        this.clock = clock;
    }

    /**
     * 指定されたIDのイベントを検査し、転記試行のための情報を提供します。
     * 
     * @param id イベントID
     * @return 転記試行に必要な情報を含むAttemptレコード
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public Attempt inspect(long id) {
        var e = events.findById(id).orElseThrow(() -> new RuleViolation("EVENT_MISSING", "イベントがありません。"));
        return new Attempt(e.id(), e.sourceId(), e.lockVersion());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public EventView post(Attempt attempt) {
        // 初期版はDBロック方式。処理中に銀行API等へ接続しない。
        ledger.lockConsumption();
        var j = journals.findForUpdate(attempt.journalId())
                .orElseThrow(() -> new RuleViolation("SOURCE_MISSING", "元仕訳がありません。"));

        var e = events.findForUpdate(attempt.eventId())
                .orElseThrow(() -> new RuleViolation("EVENT_MISSING", "イベントがありません。"));

        require(e.sourceId().equals(j.id()), "SOURCE_MISMATCH", "元仕訳が一致しません。");

        if (e.status() == AccountingEvent.Status.SUCCEEDED)
            return e.view();

        require(access.allowed(e.requestedBy(), JournalAccess.Operation.POST, null)
                && access.allowed(e.requestedBy(), JournalAccess.Operation.POST, j.view()), "POST_ACCESS_REVOKED",
                "転記要求者の権限が失効しています。");

        e.begin(attempt.expectedLockVersion());

        events.flush();

        require(j.revision() == e.eventVersion(), "STALE_EVENT", "元仕訳が変更されています。再承認・新しい転記要求が必要です。");

        j.requireApproved();

        workflow.verifyApproved(j.view());
        ledger.validatePosting(j.view());

        if (j.originalJournalId() != null) {
            var original = journals.findForUpdate(j.originalJournalId())
                    .orElseThrow(() -> new RuleViolation("SOURCE_MISSING", "元仕訳がありません。"));
            require("POSTED".equals(original.view().accountingStatus()), "ORIGINAL_NOT_POSTED", "元仕訳は転記済みである必要があります。");

            ledger.requireNotConsumed(original.id());
        }

        var before = j.view();
        j.post(e.id(), e.requestedBy(), OffsetDateTime.now(clock));
        journals.flush();
        em.refresh(j);
        workflow.transition("POST", before, j.view(), e.requestedBy(), e.traceId());
        e.success(OffsetDateTime.now(clock));
        events.flush();
        audit.append(j.id(), "POST", "JOURNAL_WORKER", before, j.view(), null, e.traceId(), e.id());
        return e.view();
    }

    /**
     * 転記の失敗を記録します。
     * 
     * @param attempt 転記試行情報
     * @param message 失敗メッセージ
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Attempt attempt, String message) {
        // 成功と同じロック順序。別workerの成功や新しい失敗を古い処理が上書きしない。
        journals.findForUpdate(attempt.journalId())
                .orElseThrow(() -> new RuleViolation("SOURCE_MISSING", "元仕訳がありません。"));
        var e = events.findForUpdate(attempt.eventId())
                .orElseThrow(() -> new RuleViolation("EVENT_MISSING", "イベントがありません。"));
        if (e.failIfCurrent(attempt.expectedLockVersion(), message, OffsetDateTime.now(clock))) {
            events.flush();
            audit.append(e.sourceId(), "POST_FAILED", "JOURNAL_WORKER", null, e.view(), null, e.traceId(), e.id());
        }
    }

}
