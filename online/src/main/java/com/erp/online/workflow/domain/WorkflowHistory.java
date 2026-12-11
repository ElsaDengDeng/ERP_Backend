package com.erp.online.workflow.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "F_WorkflowHistory")
public class WorkflowHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "WorkflowHistory_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "WorkflowInstance_ID")
    private WorkflowInstance workflowInstance;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "WorkflowTransition_ID")
    private WorkflowTransition transition;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "FromNode_ID")
    private WorkflowNode fromNode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ToNode_ID")
    private WorkflowNode toNode;

    @Column(name = "WorkflowHistory_ExecutedBy", nullable = false, length = 100)
    private String executedBy;

    @Column(name = "WorkflowHistory_ExecutedAt", nullable = false)
    private OffsetDateTime executedAt;

    @Column(name = "WorkflowHistory_Comment", nullable = false, length = 250)
    private String comment;

    @Column(name = "WorkflowHistory_ContextData", nullable = false, length = 250)
    private String contextData;

    protected WorkflowHistory() { }

    public WorkflowHistory(
        WorkflowInstance workflowInstance,
        WorkflowTransition transition,
        WorkflowNode fromNode,
        WorkflowNode toNode,
        String executedBy,
        String comment,
        String contextData
    ) {
        this.workflowInstance = workflowInstance;
        this.transition = transition;
        this.fromNode = fromNode;
        this.toNode = toNode;
        this.executedBy = executedBy;
        this.comment = comment == null ? "" : comment;
        this.contextData = contextData == null ? "{}" : contextData;
        this.executedAt = OffsetDateTime.now();
    }
}
