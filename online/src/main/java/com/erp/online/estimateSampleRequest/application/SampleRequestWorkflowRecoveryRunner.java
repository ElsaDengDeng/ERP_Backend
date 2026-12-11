package com.erp.online.estimateSampleRequest.application;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Enabled only by an explicit, finite list of document IDs. */
@Component
@ConditionalOnProperty(name = "erp.workflow.sample-request-recovery.ids")
public class SampleRequestWorkflowRecoveryRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SampleRequestWorkflowRecoveryRunner.class);
    private final SampleRequestWorkflowRecoveryService service;
    private final List<Long> ids;

    public SampleRequestWorkflowRecoveryRunner(SampleRequestWorkflowRecoveryService service,
            @Value("${erp.workflow.sample-request-recovery.ids}") List<Long> ids) {
        this.service = service;
        this.ids = ids;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (ids.isEmpty() || ids.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("補完する見積依頼書の正のIDを指定してください。");
        }
        for (Long id : ids.stream().distinct().toList()) {
            boolean created = service.recover(id);
            log.info("event=sample-request.workflow.recovery businessId={} created={}", id, created);
        }
    }
}
