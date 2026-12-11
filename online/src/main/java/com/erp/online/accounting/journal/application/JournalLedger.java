package com.erp.online.accounting.journal.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import com.erp.online.accounting.journal.application.dto.JournalModels.*;

public interface JournalLedger {
    Map<Integer, BigDecimal> taxRates(Draft draft);

    void validatePeriod(long periodId, LocalDate postingDate, boolean mustBeOpen);

    void validatePosting(View journal);

    void lockConsumption();

    void requireNotConsumed(long journalId);
}
