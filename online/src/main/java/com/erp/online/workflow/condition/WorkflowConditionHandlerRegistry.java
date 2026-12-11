package com.erp.online.workflow.condition;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
@Component
public class WorkflowConditionHandlerRegistry {
    private final Map<String, WorkflowConditionHandler> handlers;

    public WorkflowConditionHandlerRegistry(List<WorkflowConditionHandler> handlers) {
        this.handlers = handlers.stream()
                .collect(Collectors.toUnmodifiableMap(WorkflowConditionHandler::key, Function.identity()));
    }


    public WorkflowConditionHandler get(String key) {
        WorkflowConditionHandler handler = handlers.get(key);
        if (handler == null) {
            throw new IllegalStateException("Workflow Condition Handlerが存在しません: " + key);
        }
        return handler;
    }
}
