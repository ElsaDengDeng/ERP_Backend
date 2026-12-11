package com.erp.online.workflow.domain;

/**
 * InvalidWorkflowDefinitionException
 */
public class InvalidWorkflowDefinitionException extends RuntimeException {
    public InvalidWorkflowDefinitionException(
            String message) {
        super(message);
    }
}
