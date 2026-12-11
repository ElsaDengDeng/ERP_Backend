package com.erp.online.workflow.domain;

public interface WorkflowConditionEvaluator {
    boolean evaluate(String expression, WorkflowExecutionContext context);
}
