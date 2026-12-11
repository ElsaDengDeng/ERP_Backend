package com.erp.online.accounting.journal.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.slf4j.*;

import com.erp.online.accounting.journal.repository.AccountingEventRepository;

@Component
@ConditionalOnProperty(name = "accounting.journal.worker.enabled", havingValue = "true")
public class JournalPostingScheduler {
    private static final Logger log = LoggerFactory.getLogger(JournalPostingScheduler.class);
    private final AccountingEventRepository events;
    private final JournalPostingWorker worker;
    private final int maxAttempts;

    public JournalPostingScheduler(AccountingEventRepository events, JournalPostingWorker worker,
            @Value("${accounting.journal.worker.max-attempts:5}") int maxAttempts) {
        if (maxAttempts < 1 || maxAttempts > 100)
            throw new IllegalArgumentException("max-attemptsは1～100です。");
        this.events = events;
        this.worker = worker;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${accounting.journal.worker.delay-ms:5000}")
    public void poll() {
        for (Long id : events.findRetryableIds(
                java.util.List.of(com.erp.online.accounting.journal.domain.AccountingEvent.Status.PENDING,
                        com.erp.online.accounting.journal.domain.AccountingEvent.Status.FAILED),
                maxAttempts, PageRequest.of(0, 20))) {
            try {
                worker.process(id);
            } catch (RuntimeException error) {
                log.warn("journal worker retry deferred eventId={}", id);
            }
        }
    }
}
