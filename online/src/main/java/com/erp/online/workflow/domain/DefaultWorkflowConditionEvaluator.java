package com.erp.online.workflow.domain;

public class DefaultWorkflowConditionEvaluator implements WorkflowConditionEvaluator {
    @Override
    public boolean evaluate(String expression, WorkflowExecutionContext context) {
        if (expression == null || expression.isBlank()) {
            return true;
        }
        /*
         * 将来的にはここで
         *
         * CONDITION_HANDLER:xxx
         * JSON rule
         *
         * 等を解析する。
         *
         * 任意SpELをDBから直接実行する設計にはしない。
         */
        throw new IllegalArgumentException("未対応のWorkflow Conditionです:" + expression);
    }
}
