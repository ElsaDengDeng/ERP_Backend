package com.erp.online.accounting.journal.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import com.erp.online.accounting.journal.application.dto.JournalModels.*;


@Entity
@Table(name = "T_JournalLine", schema = "dbo")
public class JournalLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "JournalLine_ID")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Journal_ID", nullable = false)
    private Journal journal;
    @Column(name = "`LineNo`")
    private int lineNo;
    @Column(name = "Account_ID")
    private Long accountId;
    @Column(name = "SubAccount_ID")
    private Long subAccountId;
    @org.hibernate.annotations.Nationalized
    @Column(name = "Description", length = 500)
    private String description;
    @Column(name = "DebitAmount", precision = 19, scale = 2)
    private BigDecimal debit;
    @Column(name = "CreditAmount", precision = 19, scale = 2)
    private BigDecimal credit;
    @Column(name = "TaxCode_ID")
    private Long taxCodeId;
    @Column(name = "TaxRateSnapshot", precision = 9, scale = 6)
    private BigDecimal taxRate;
    @Column(name = "Customer_ID")
    private Long customerId;
    @Column(name = "Supplier_ID")
    private Long supplierId;
    @Column(name = "BankAccount_ID")
    private Long bankAccountId;
    @Column(name = "DueDate")
    private LocalDate dueDate;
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

    protected JournalLine() {
    }

    JournalLine(Journal journal, LineInput input, BigDecimal rate, String actor, OffsetDateTime now) {
        this.journal = journal;
        this.createdAt = now;
        this.createdBy = actor;
        change(input, rate, actor, now);
    }

    void change(LineInput input, BigDecimal rate, String actor, OffsetDateTime now) {
        this.lineNo = input.lineNo();
        this.accountId = input.accountId();
        this.subAccountId = input.subAccountId();
        this.description = input.description();
        this.debit = input.debit();
        this.credit = input.credit();
        this.taxCodeId = input.taxCodeId();
        this.taxRate = rate;
        this.customerId = input.customerId();
        this.supplierId = input.supplierId();
        this.bankAccountId = input.bankAccountId();
        this.dueDate = input.dueDate();
        this.updatedAt = now;
        this.updatedBy = actor;
    }

    public int lineNo() {
        return lineNo;
    }

    public LineView view() {
        return new LineView(id, lineNo, accountId, subAccountId, description, debit, credit, taxCodeId, taxRate,
                customerId, supplierId, bankAccountId, dueDate);
    }
}
