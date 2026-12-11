package com.erp.online.workflow.domain;

import jakarta.persistence.*;

@Entity 
@Table(name = "F_WorkflowTransition")
public class WorkflowTransition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "WorkflowTransition_ID")
    private Long id;

    @ManyToOne (fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "WorkflowDefinition_ID")
    private WorkflowDefinition workflowDefinition;

    @Column(name = "WorkflowTransition_Code", nullable = false, length = 100)
    private String transitionCode;

    @ManyToOne (fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "WorkflowTransition_FromNodeID")
    private WorkflowNode fromNode;

    @ManyToOne (fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "WorkflowTransition_ToNodeID")
    private WorkflowNode toNode;

    @Column(name = "WorkflowTransition_TransitionName", nullable = false, length = 200)
    private String transitionName;

    @Column(name = "WorkflowTransition_ConditionExpression")
    private String conditionExpression;

    @Column(name = "WorkflowTransition_Priority")
    private Integer priority;

    @Column(name = "WorkflowTransition_Active")
    private Boolean active;

    protected WorkflowTransition() {
    }

    public Long getId() {
        return id;
    }

    public String getTransitionCode() {
        return transitionCode;
    }

    public String getTransitionName() {
        return transitionName;
    }

    public WorkflowNode getFromNode() {
        return fromNode;
    }

    public WorkflowNode getToNode() {
        return toNode;
    }

    public String getConditionExpression() {
        return conditionExpression;
    }

    public WorkflowDefinition getWorkflowDefinition() {
        return workflowDefinition;
    }

    
}
