package com.erp.online.accounting.journal.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.erp.online.accounting.journal.application.dto.JournalModels.*;

import static com.erp.online.accounting.journal.domain.RuleViolation.require;

@Entity
@Table(name = "T_Journal", schema = "dbo")
public class Journal {
    public enum AccountingStatus {
        DRAFT, POSTED
    }

    public enum ApprovalStatus {
        NOT_SUBMITTED, SUBMITTED, APPROVED, REJECTED
    }

    /**
     * 仕訳伝票の種類。
     */
    public enum SourceType {
        MANUAL, // 手動
        AUTO // 自動
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Journal_ID")
    private Long id;
    @Column(name = "JournalNo", length = 40)
    private String journalNo;
    @Column(name = "FiscalPeriod_ID")
    private Long fiscalPeriodId;
    @Column(name = "DocumentDate")
    private java.time.LocalDate documentDate;
    @Column(name = "PostingDate")
    private java.time.LocalDate postingDate;
    @org.hibernate.annotations.Nationalized
    @Column(name = "Description", length = 500)
    private String description;
    @Column(name = "CurrencyCode", length = 3, columnDefinition = "char(3)")
    private String currencyCode = "JPY";
    @Enumerated(EnumType.STRING)
    @Column(name = "SourceType", length = 10)
    private SourceType sourceType = SourceType.MANUAL;
    @Enumerated(EnumType.STRING)
    @Column(name = "Status", length = 10)
    private AccountingStatus status = AccountingStatus.DRAFT;
    @Enumerated(EnumType.STRING)
    @Column(name = "ApprovalStatus", length = 20)
    private ApprovalStatus approvalStatus = ApprovalStatus.NOT_SUBMITTED;
    // FinancialRevisionは補助SQLのトリガーが更新する。JPAから採番・上書きしない。
    @Column(name = "FinancialRevision", insertable = false, updatable = false)
    private long financialRevision;
    @Column(name = "ApprovedRevision")
    private Long approvedRevision;
    @org.hibernate.annotations.Nationalized
    @Column(name = "SubmittedBy", length = 100)
    private String submittedBy;
    @Column(name = "SubmittedAt")
    private OffsetDateTime submittedAt;
    @org.hibernate.annotations.Nationalized
    @Column(name = "ApprovedBy", length = 100)
    private String approvedBy;
    @Column(name = "ApprovedAt")
    private OffsetDateTime approvedAt;
    @Column(name = "OriginalJournal_ID")
    private Long originalJournalId;
    @org.hibernate.annotations.Nationalized
    @Column(name = "ReversalReason", length = 500)
    private String reversalReason;
    @Column(name = "AccountingEvent_ID")
    private Long accountingEventId;
    @Column(name = "PostedAt")
    private OffsetDateTime postedAt;
    @org.hibernate.annotations.Nationalized
    @Column(name = "PostedBy", length = 100)
    private String postedBy;
    @Column(name = "CreatedAt")
    private OffsetDateTime createdAt;
    @org.hibernate.annotations.Nationalized
    @Column(name = "CreatedBy", length = 100)
    private String createdBy;
    @Column(name = "UpdatedAt")
    private OffsetDateTime updatedAt;
    @org.hibernate.annotations.Nationalized
    @Column(name = "UpdatedBy", length = 100)
    private String updatedBy;

    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "VersionNo", insertable = false, updatable = false, columnDefinition = "rowversion")
    private byte[] rowVersion;
    @OneToMany(mappedBy = "journal", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo ASC")
    private List<JournalLine> lines = new ArrayList<>();

    protected Journal() {
    }

    /**
     * 新しい仕訳伝票を作成
     * 
     * @param draft 仕訳のドラフトデータ
     * @param rates 明細行の金額換算レート
     * @param actor 操作者
     * @param now   操作日時
     * @return 新しい作成された仕訳伝票インスタンス
     */
    public static Journal create(Draft draft, Map<Integer, BigDecimal> rates, String actor, OffsetDateTime now) {
        JournalRules.validateDraft(draft);
        var journal = new Journal();
        journal.createdAt = now;
        journal.createdBy = actor;
        journal.replace(draft, rates, actor, now);
        return journal;
    }

    /**
     * 仕訳伝票の内容を置き換えます。
     * 
     * @param draft 仕訳伝票のドラフトデータ。
     * @param rates 明細行の金額換算レート。
     * @param actor 操作者
     * @param now   操作日時
     */
    public void replace(Draft draft, Map<Integer, BigDecimal> rates, String actor, OffsetDateTime now) {
        requireEditable();
        require(originalJournalId == null, "REVERSAL_IMMUTABLE", "逆仕訳の金額・科目は元仕訳から固定します。");
        JournalRules.validateDraft(draft);
        this.journalNo = draft.journalNo();
        this.fiscalPeriodId = draft.fiscalPeriodId();
        this.documentDate = draft.documentDate();
        this.postingDate = draft.postingDate();
        this.description = draft.description();
        Set<Integer> keep = new HashSet<>();
        draft.lines().forEach(l -> keep.add(l.lineNo()));
        lines.removeIf(l -> !keep.contains(l.lineNo()));
        for (var input : draft.lines()) {
            JournalLine line = lines.stream().filter(l -> l.lineNo() == input.lineNo()).findFirst().orElse(null);
            if (line == null)
                lines.add(new JournalLine(this, input, rates.get(input.lineNo()), actor, now));
            else
                line.change(input, rates.get(input.lineNo()), actor, now);
        }
        clearApproval();
        touch(actor, now);
    }

    /**
     * 逆仕訳伝票を生成します。
     * 
     * @param original 元の仕訳伝票。
     * @param request  逆仕訳要求データ。
     * @param actor    操作者
     * @param now      操作日時
     * @return 新しい逆仕訳伝票インスタンス
     */
    public static Journal reversalOf(Journal original, Reverse request, String actor, OffsetDateTime now) {
        require(original.status == AccountingStatus.POSTED, "NOT_POSTED", "元仕訳は転記済みである必要があります。");
        require(original.sourceType == SourceType.MANUAL, "SOURCE_CORRECTION", "自動仕訳は元業務伝票から訂正してください。");
        require(original.originalJournalId == null, "REVERSE_REVERSAL", "逆仕訳の再取消は初期版では扱いません。");

        var inputs = original.lines.stream().map(JournalLine::view)
                .map(l -> new LineInput(l.lineNo(), l.accountId(), l.subAccountId(), l.description(), l.credit(),
                        l.debit(), l.taxCodeId(), l.customerId(), l.supplierId(), l.bankAccountId(), l.dueDate()))
                .toList();

        Map<Integer, BigDecimal> rates = new HashMap<>();

        original.lines.forEach(l -> rates.put(l.lineNo(), l.view().taxRate()));

        var draft = new Draft("RV_" + UUID.randomUUID(), request.fiscalPeriodId(), original.documentDate,
                request.postingDate(), "逆仕訳: " + original.journalNo, inputs);

        Journal result = create(draft, rates, actor, now);
        result.originalJournalId = original.id;
        result.reversalReason = JournalRules.reason(request.reason());
        return result;
    }

    /**
     * 仕訳伝票を承認のために提出します。
     * 
     * @param actor 提出者。
     * @param now   提出日時。
     */
    public void submit(String actor, OffsetDateTime now) {
        requireEditable();
        JournalRules.requireBalanced(lines.stream().map(JournalLine::view).toList());
        require(approvalStatus != ApprovalStatus.APPROVED, "ALREADY_APPROVED", "承認済みです。");
        submittedBy = actor;
        submittedAt = now;
        approvedBy = null;
        approvedAt = null;
        approvedRevision = null;
        approvalStatus = ApprovalStatus.SUBMITTED;
        touch(actor, now);
    }

    /**
     * 逆仕訳伝票の日付と期間を再スケジュールします。
     * 
     * @param request
     * @param actor
     * @param now
     */
    public void rescheduleReversal(Reverse request, String actor, OffsetDateTime now) {
        requireEditable();
        require(originalJournalId != null, "NOT_REVERSAL", "逆仕訳ではありません。");
        fiscalPeriodId = request.fiscalPeriodId();
        postingDate = request.postingDate();
        reversalReason = JournalRules.reason(request.reason());
        clearApproval();
        touch(actor, now);
    }

    /**
     * 仕訳伝票を承認します。
     * 
     * @param actor 承認者。
     * @param now   承認日時。
     */
    public void approve(String actor, OffsetDateTime now) {
        approve(actor, now, false);
    }

    public boolean isSelfApproval(String actor) {
        return actor.equalsIgnoreCase(submittedBy) || actor.equalsIgnoreCase(createdBy);
    }

    public void approve(String actor, OffsetDateTime now, boolean administrator) {
        requireSubmitted();
        require(administrator || !isSelfApproval(actor), "SELF_APPROVAL",
                "作成者・申請者の自己承認は禁止です。");
        approvalStatus = ApprovalStatus.APPROVED;
        approvedRevision = financialRevision;
        approvedBy = actor;
        approvedAt = now;
        touch(actor, now);
    }

    /**
     * 仕訳伝票を却下します。
     * 
     * @param actor 却下者。
     * @param now   却下日時。
     */
    public void reject(String actor, OffsetDateTime now) {
        requireSubmitted();
        approvalStatus = ApprovalStatus.REJECTED;
        touch(actor, now);
    }

    /**
     * 提出済みの仕訳伝票を取り下げます。
     * 
     * @param actor 取下げ者。
     * @param now   取下げ日時。
     */
    public void withdraw(String actor, OffsetDateTime now) {
        requireSubmitted();
        require(actor.equals(submittedBy), "NOT_REQUESTER", "申請者のみ取下げできます。");
        clearApproval();
        touch(actor, now);
    }

    /**
     * 仕訳伝票が承認済みであり、転記条件を満たしているかを確認します。 条件を満たしていない場合、例外をスローします。
     * 
     * @param eventId 転記イベントID。
     * @param actor   転記者。
     * @param now     転記日時。
     */
    public void requireApproved() {
        require(status == AccountingStatus.DRAFT && sourceType == SourceType.MANUAL, "NOT_MANUAL_DRAFT",
                "手入力の下書きのみ転記できます。");
        require(approvalStatus == ApprovalStatus.APPROVED && approvedRevision != null
                && approvedRevision == financialRevision, "STALE_APPROVAL", "現在の伝票版に対する承認が必要です。");
    }

    /**
     * 仕訳伝票を転記します。
     * 
     * @param eventId 会計イベントID。
     * @param actor   転记者。
     * @param now     転記日時。
     */
    public void post(long eventId, String actor, OffsetDateTime now) {
        requireApproved();
        JournalRules.requireBalanced(lines.stream().map(JournalLine::view).toList());
        accountingEventId = eventId;
        status = AccountingStatus.POSTED;
        postedBy = actor;
        postedAt = now;
        touch(actor, now);
    }

    private void requireEditable() {
        require(status == AccountingStatus.DRAFT && sourceType == SourceType.MANUAL, "IMMUTABLE", "転記済み・自動仕訳は編集できません。");
        require(approvalStatus != ApprovalStatus.SUBMITTED, "SUBMITTED", "申請中は編集できません。先に取下げてください。");
    }

    private void requireSubmitted() {
        require(status == AccountingStatus.DRAFT && approvalStatus == ApprovalStatus.SUBMITTED, "NOT_SUBMITTED",
                "承認待ちの仕訳ではありません。");
    }

    private void clearApproval() {
        approvalStatus = ApprovalStatus.NOT_SUBMITTED;
        submittedBy = null;
        submittedAt = null;
        approvedBy = null;
        approvedAt = null;
        approvedRevision = null;
    }

    /**
     * 仕訳伝票を更新します。
     * 
     * @param actor 更新者。
     * @param now   更新日時。
     */
    private void touch(String actor, OffsetDateTime now) {
        updatedBy = actor;
        updatedAt = now;
    }

    /**
     * 仕訳伝票のバージョンが期待されるバージョンと一致するかを確認します（楽観的ロック用）。
     * 
     * @param expected 期待されるバージョン文字列（ROWVERSIONの16進数表現）。
     */
    public void checkVersion(String expected) {
        require(expected != null && expected.matches("[0-9a-fA-F]{16}"), "VERSION_REQUIRED", "8バイトのROWVERSIONが必要です。");
        require(rowVersion != null && HexFormat.of().formatHex(rowVersion).equalsIgnoreCase(expected), "STALE_VERSION",
                "伝票が更新されています。再取得してください。");
    }

    public Long id() {
        return id;
    }

    public Long originalJournalId() {
        return originalJournalId;
    }

    public long revision() {
        return financialRevision;
    }

    /**
     * 仕訳伝票のビューオブジェクトを取得します。すべての詳細情報と明細行が含まれます。
     * 
     * @return 仕訳伝票のビューオブジェクト。
     */
    public View view() {
        var views = lines.stream().sorted(Comparator.comparingInt(JournalLine::lineNo)).map(JournalLine::view).toList();
        BigDecimal debit = views.stream().map(LineView::debit).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = views.stream().map(LineView::credit).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new View(id, journalNo, fiscalPeriodId, documentDate, postingDate, description, currencyCode,
                sourceType.name(), status.name(), approvalStatus.name(), financialRevision, approvedRevision,
                rowVersion == null ? null : HexFormat.of().formatHex(rowVersion), submittedBy, approvedBy, postedAt,
                postedBy, originalJournalId, reversalReason, debit, credit, views);
    }
}
