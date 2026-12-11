package com.erp.online.workflow.domain;

import java.time.OffsetDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "F_WorkflowInstance")
public class WorkflowInstance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "WorkflowInstance_ID", nullable = false)
    private Long id;

    @Column(name = "WorkflowInstance_StartedAt", nullable = false)
    private OffsetDateTime startedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "WorkflowDefinition_ID", nullable = false)
    private WorkflowDefinition workflowDefinition;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "CurrentNode_ID", nullable = false)
    private WorkflowNode currentNode;

    @Column(name = "WorkflowInstance_BusinessType", nullable = false, length = 100)
    private String businessType;

    @Column(name = "WorkflowInstance_BusinessId", nullable = false)
    private Long businessId;

    // The deployed compatibility schema contains both status columns.
    @Column(name = "WorkflowInstance_Status", nullable = false, length = 30)
    private String instanceStatus;

    @Version
    @Column(name = "WorkflowInstance_LockVersion", nullable = false)
    private Long lockVersion;

    protected WorkflowInstance() {
    }

    public static WorkflowInstance start(
            WorkflowDefinition definition,
            WorkflowNode initialNode,
            String businessType,
            Long businessId) {
        if (!initialNode.isInitialNode()) {
            throw new IllegalArgumentException("Initial Nodeではありません。");
        }

        WorkflowInstance instance = new WorkflowInstance();

        instance.workflowDefinition = definition;
        instance.currentNode = initialNode;
        instance.businessType = businessType;
        instance.businessId = businessId;
        instance.instanceStatus = "RUNNING";
        instance.startedAt = OffsetDateTime.now();

        return instance;
    }

    public void moveTo(WorkflowNode nextNode) {
        this.currentNode = nextNode;

        if (nextNode.isTerminalNode()) {
            this.instanceStatus = "COMPLETED";
        }
    }

    public Long getId() {
        return id;
    }

    public WorkflowNode getCurrentNode() {
        return currentNode;
    }

    public WorkflowDefinition getWorkflowDefinition() {
        return workflowDefinition;
    }

    public Long getBusinessId() {
        return businessId;
    }

    public String getBusinessType() {
        return businessType;
    }

    public String getInstanceStatus() {
        return instanceStatus;
    }
}
