package com.erp.online.workflow.domain;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "F_WorkflowAction")
public class WorkflowAction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "WorkflowAction_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WorkflowDefinition_ID")
    private WorkflowDefinition workflowDefinition;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WorkflowTransition_ID")
    private WorkflowTransition transition;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WorkflowNode_ID")
    private WorkflowNode node;

    @Column(name = "WorkflowAction_Code", nullable = false, length = 100)
    private String actionCode;

    @Column(name = "WorkflowAction_Type", nullable = false, length = 50)
    private String actionType;

    @Column(name = "WorkflowAction_TriggerType", nullable = false, length = 30)
    private String triggerType;

    @Column(name = "WorkflowAction_ExecutionOrder", nullable = false)
    private Integer executionOrder;

    @Column(name = "WorkflowAction_HandlerKey", nullable = false)
    private String handlerKey;

    @Column(name = "WorkflowAction_Parameters", nullable = false)
    private String parameters;

    @Column(name = "WorkflowAction_Active", nullable = false)
    private Boolean active;

    protected WorkflowAction() {
    }

    public String getActionCode() {
        return actionCode;
    }

    public String getHandlerKey() {
        return handlerKey;
    }

    public String getTriggerType() {
        return triggerType;
    }

    public String getParameters() {
        return parameters;
    }

    public WorkflowTransition getTransition() {
        return transition;
    }

    public WorkflowNode getWorkflowNode() {
        return node;
    }

    public WorkflowDefinition getWorkflowDefinition() {
        return workflowDefinition;
    }
}
