package com.erp.online.workflow.application.dto;

import java.util.Map;

public record WorkflowActionRequest(
        Map<String, Object> payload) {
    public WorkflowActionRequest {
        payload = payload == null
                ? Map.of()
                : Map.copyOf(payload);
    }

    public static WorkflowActionRequest empty() {
        return new WorkflowActionRequest(Map.of());
    }
}