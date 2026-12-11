package com.erp.online.accounting.journal;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import com.erp.online.accounting.journal.controller.JournalExceptionHandler;
import com.erp.online.accounting.journal.domain.RuleViolation;

class JournalExceptionHandlerTest {
    private final JournalExceptionHandler handler=new JournalExceptionHandler();
    @Test void returnsVersionConflictForReload() {
        var result=handler.ruleViolation(new RuleViolation("STALE_VERSION","再読み込みしてください。"));
        assertEquals(409,result.getStatusCode().value());
        assertEquals("STALE_VERSION",result.getBody().get("code"));
        assertEquals("再読み込みしてください。",result.getBody().get("message"));
    }
    @Test void explainsMissingWorkflowAndInvalidBusinessInput() {
        assertEquals(503,handler.ruleViolation(new RuleViolation("WORKFLOW_NOT_CONFIGURED","承認連携が必要です。" )).getStatusCode().value());
        assertEquals(422,handler.ruleViolation(new RuleViolation("UNBALANCED","借貸が一致しません。" )).getStatusCode().value());
    }
}
