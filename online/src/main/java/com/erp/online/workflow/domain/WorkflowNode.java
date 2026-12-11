package com.erp.online.workflow.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "F_WorkflowNode")
public class WorkflowNode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "WorkflowNode_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "WorkflowDefinition_ID", nullable = false)
    private WorkflowDefinition workflowDefinition;

    @Column(name = "WorkflowNode_Code", nullable = false, length = 100)
    private String nodeCode;

    @Column(name = "WorkflowNode_Name", nullable = false, length = 200)
    private String nodeName;

    @Column(name = "WorkflowNode_Type", nullable = false, length = 30)
    private String nodeType;

    @Column(name = "WorkflowNode_InitialNode", nullable = false)
    private Boolean initialNode;

    @Column(name = "WorkflowNode_TerminalNode", nullable = false)
    private Boolean terminalNode;

    @Column(name = "WorkflowNode_DisplayOrder", nullable = false)
    private Integer displayOrder;

    @Column(name = "WorkflowNode_Properties", nullable = false)
    private String properties;

    protected WorkflowNode() {
    }

    public Long getId() {
        return id;
    }

    public String getNodeCode() {
        return nodeCode;
    }

    public String getNodeName() {
        return nodeName;
    }

    public Boolean isInitialNode() {
        return initialNode;
    }

    public Boolean isTerminalNode() {
        return terminalNode;
    }

    public String getProperties() {
        return properties;
    }

    public WorkflowDefinition getWorkflowDefinition() {
        return workflowDefinition;
    }

    public static WorkflowNode create(WorkflowDefinition definition, String code, String name, boolean initial,
            boolean terminal, int displayOrder) {

        WorkflowNode node = new WorkflowNode();
        node.workflowDefinition = definition;
        node.nodeCode = code;
        node.nodeName = name;
        node.nodeType = terminal ? "END" : "STATE";
        node.initialNode = initial;
        node.terminalNode = terminal;
        node.displayOrder = displayOrder;
        node.properties = "{\"autoAdvance\":false}";

        return node;
    }
}
