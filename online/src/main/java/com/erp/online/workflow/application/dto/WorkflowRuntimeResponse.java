package com.erp.online.workflow.application.dto;

import java.util.List;


public record WorkflowRuntimeResponse(
        Long workflowInstanceId,
        String workflowCode,
        Integer workflowVersion,
        String businessType,
        Long businessId,
        String instanceStatus,
        Node currentNode,
        List<Transition> availableTransitions) {

    public record Node(
            Long nodeId,
            String code,
            String name,
            boolean terminal) {
    }

    public record Transition(
            Long transitionId,
            String code,
            String name) {
    }
}
