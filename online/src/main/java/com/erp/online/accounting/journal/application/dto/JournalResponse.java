package com.erp.online.accounting.journal.application.dto;

import java.time.LocalDate;

public record JournalResponse(
    Long id, 
    String journalNo,
    Long fiscalPeriodId,
    String fiscalPeriodName,
    LocalDate documentDate, 
    LocalDate postingDate, 
    String description,
    String currencyCode,
    String sourceType,
    String sourceDocumentNo,
    String status,
    LocalDate postedDateAt,
    String postedBy,
    Integer versionNo
) {

}
