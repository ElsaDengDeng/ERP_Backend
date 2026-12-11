package com.erp.online.accounting.journal.application.dto;

import java.time.LocalDate;

public record JournalListResponse(
    Long id, 
    String journalNo,
    Long fiscalPeriodId,
    String fiscalPeriodName,
    LocalDate documentDate, 
    LocalDate postingDate, 
    String description,
    String currencyCode,
    String sourceType,
    String status) {

}
