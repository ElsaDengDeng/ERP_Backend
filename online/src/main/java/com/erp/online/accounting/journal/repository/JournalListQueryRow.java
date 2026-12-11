package com.erp.online.accounting.journal.repository;

import java.time.LocalDate;

import com.erp.online.accounting.journal.domain.Journal.AccountingStatus;
import com.erp.online.accounting.journal.domain.Journal.ApprovalStatus;

public record JournalListQueryRow(Long id, String journalNo, LocalDate documentDate, LocalDate postingDate,
        String description, AccountingStatus accountingStatus, ApprovalStatus approvalStatus, long financialRevision,
        com.erp.online.accounting.journal.domain.Journal.SourceType sourceType, java.math.BigDecimal debitTotal,
        java.math.BigDecimal creditTotal) {
}
