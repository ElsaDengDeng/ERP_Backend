package com.erp.online.accounting.journal.application.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.*;

/** 仕訳ヘッダ下書きの作成専用。既存の明細付きJournalModels.Draftとは別契約。 */
public record JournalCreateRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{1,40}") String journalNo,
        @NotNull @Positive Long fiscalPeriodId, @NotNull LocalDate documentDate, @NotNull LocalDate postingDate,
        @NotBlank @Size(max = 500) String description) {

}
