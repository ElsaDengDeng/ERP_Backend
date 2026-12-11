package com.erp.online.workflow.condition;

import org.springframework.stereotype.Component;

import com.erp.online.workflow.domain.WorkflowConditionEvaluator;
import com.erp.online.workflow.domain.WorkflowExecutionContext;

@Component
public class MetadataWorkflowConditionEvaluator implements WorkflowConditionEvaluator {
    private static final String HANDLER_PREFIX = "HANDLER:";

    private final WorkflowConditionHandlerRegistry registry;

    public MetadataWorkflowConditionEvaluator(WorkflowConditionHandlerRegistry registry) {
        this.registry = registry;
    }

    @Override
    public boolean evaluate(String expression, WorkflowExecutionContext context) {
        if (expression == null || expression.isBlank()) {
            return true;
        }

        if (!expression.startsWith(HANDLER_PREFIX)) {
            throw new IllegalArgumentException(
                    "未対応のConditionExpressionです: "
                            + expression);
        }

        String handlerKey = expression.substring(HANDLER_PREFIX.length());

        return registry.get(handlerKey).evaluate(context);
    }
}
