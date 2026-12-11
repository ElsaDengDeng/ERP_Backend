package com.erp.online.accounting.journal.application;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JournalConfiguration {
    @Bean
    @ConditionalOnMissingBean(JournalAccess.class)
    JournalAccess denyUnconfiguredAccess() {
        return (actor, operation, journal) -> false;
    }

    @Bean
    @ConditionalOnMissingBean(JournalApprovalWorkflow.class)
    JournalApprovalWorkflow unconfiguredWorkflow() {
        return new JournalApprovalWorkflow() {
            private void missing() {
                throw new com.erp.online.accounting.journal.domain.RuleViolation("WORKFLOW_NOT_CONFIGURED",
                        "既存ワークフローとの版付き承認連携が必要です。");
            }

            public void transition(String action,
                    com.erp.online.accounting.journal.application.dto.JournalModels.View before,
                    com.erp.online.accounting.journal.application.dto.JournalModels.View after, String actor,
                    java.util.UUID trace) {
                missing();
            }

            public void verifyApproved(com.erp.online.accounting.journal.application.dto.JournalModels.View journal) {
                missing();
            }
        };
    }
}
