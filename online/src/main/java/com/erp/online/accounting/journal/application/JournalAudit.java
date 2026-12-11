package com.erp.online.accounting.journal.application;

import com.erp.online.accounting.journal.domain.*;
import com.erp.online.accounting.journal.repository.AccountingAuditRepository;

import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.*;

import org.springframework.stereotype.Component;

@Component
public class JournalAudit {
    private final AccountingAuditRepository repository;
    private final ObjectMapper mapper;
    private final Clock clock;

    public JournalAudit(AccountingAuditRepository repository, ObjectMapper mapper, Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    public void append(long journalId, String action, String actor, Object before, Object after, String reason,
            UUID trace, Long eventId) {
        append(journalId,action,actor,before,after,reason,trace,eventId,Map.of());
    }

    public void append(long journalId, String action, String actor, Object before, Object after, String reason,
            UUID trace, Long eventId, Map<String,Object> metadata) {

        Map<String, Object> change = new LinkedHashMap<>();
        change.put("before", before);
        change.put("after", after);
        change.put("metadata", metadata);
        repository.save(new AccountingAuditLog(journalId, action, actor, OffsetDateTime.now(clock),
                mapper.writeValueAsString(change), reason, trace == null ? UUID.randomUUID() : trace, eventId));
    }
}
