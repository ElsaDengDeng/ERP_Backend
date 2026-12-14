package com.erp.online.workflow.application.dto;

import java.util.List;

public record WorkflowRuntimeResponse(Long workflowInstanceId, String workflowCode, Integer workflowVersion,
                String businessType, Long businessId, String instanceStatus, Node currentNode,
                List<Transition> availableTransitions, List<String> allowedOperations) {

        public WorkflowRuntimeResponse {
                availableTransitions = availableTransitions == null ? List.of() : List.copyOf(availableTransitions);

                allowedOperations = allowedOperations == null ? List.of() : List.copyOf(allowedOperations);
        }

        /**
         * 既存の呼出元との互換性を維持する。 操作権限を設定しない応答は空リストとする。
         */

        public WorkflowRuntimeResponse(Long workflowInstanceId, String workflowCode, Integer workflowVersion,
                        String businessType, Long businessId, String instanceStatus, Node currentNode,
                        List<Transition> availableTransitions) {
                this(workflowInstanceId, workflowCode, workflowVersion, businessType, businessId, instanceStatus,
                                currentNode, availableTransitions, List.of());
        }

        public record Node(Long nodeId, String code, String name, boolean terminal) {
        }

        public record Transition(Long transitionId, String code, String name) {
        }
}
