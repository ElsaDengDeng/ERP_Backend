package com.erp.online.accounting.journal.application;

import org.springframework.stereotype.Component;

import org.springframework.transaction.annotation.*;

import com.erp.online.accounting.journal.application.dto.JournalModels.EventView;
import com.erp.online.accounting.journal.domain.RuleViolation;

import org.slf4j.*;

@Component
public class JournalPostingWorker {
    private static final Logger log = LoggerFactory.getLogger(JournalPostingWorker.class);
    private final JournalPostingTransactions transactions;

    public JournalPostingWorker(JournalPostingTransactions transactions) {
        this.transactions = transactions;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public EventView process(long eventId) {
        var attempt = transactions.inspect(eventId);

        try {
            return transactions.post(attempt);
        } catch (RuntimeException error) {
            log.warn("journal posting failed eventId={}", eventId, error);
            String message = error instanceof RuleViolation r ? r.code() + ": " + r.getMessage() : "POSTING_ERROR";
            transactions.recordFailure(attempt, message);
            throw error;
        }
    }
}
