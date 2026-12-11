package com.erp.online.workflow.condition;

import com.erp.online.workflow.domain.WorkflowExecutionContext;

public interface WorkflowConditionHandler {
    String key();

    boolean evaluate(WorkflowExecutionContext context);
}
