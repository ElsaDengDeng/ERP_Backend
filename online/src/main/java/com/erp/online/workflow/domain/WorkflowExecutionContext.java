package com.erp.online.workflow.domain;

import java.util.Map;

public record WorkflowExecutionContext(

        Long workflowInstanceId,

        String businessType,

        Long businessId,

        String executedBy,

        Map<String, Object> payload) {

    public Object get(String key) {
        return payload == null
                ? null
                : payload.get(key);
    }
}