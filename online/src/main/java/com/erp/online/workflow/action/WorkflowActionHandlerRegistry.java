package com.erp.online.workflow.action;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
@Component
public class WorkflowActionHandlerRegistry {
    private final Map<String, WorkflowActionHandler> handlers;

    public WorkflowActionHandlerRegistry(List<WorkflowActionHandler> handlers) {
        this.handlers = handlers.stream()
                .collect(
                    Collectors.toUnmodifiableMap(
                        WorkflowActionHandler::handlerKey, Function.identity()
                    ));
    }

    public WorkflowActionHandler get(String handlerKey) {
        WorkflowActionHandler handler = handlers.get(handlerKey);
        if (handler == null) {
            throw new IllegalArgumentException("Workflow Action Handlerが存在しません:" + handlerKey);
        }
        return handler;
    }

    public boolean contains(String handlerKey) {
        return handlers.containsKey(handlerKey);
    }

}
