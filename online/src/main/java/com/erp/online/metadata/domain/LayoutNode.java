package com.erp.online.metadata.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "F_LayoutNode")
public class LayoutNode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LayoutNode_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "LayoutDefinition_ID", nullable = false)
    private LayoutDefinition layoutDefinition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "LayoutNode_ParentLayoutNodeId")
    private LayoutNode parent;

    @Column(name = "LayoutNode_Key", nullable = false, length = 100)
    private String key;

    @Column(name = "LayoutNode_Type", nullable = false, length = 30)
    private String nodeType;

    @Column(name = "LayoutNode_DisplayOrder", nullable = false)
    private Integer displayOrder;

    @Column(name = "LayoutNode_CssClass", length = 300)
    private String cssClass;

    @Column(name = "LayoutNode_Properties")
    private String properties;

    @Column(name = "LayoutNode_Active", nullable = false)
    private Boolean active;

    protected LayoutNode() {
    }

    public Long getId() {
        return id;
    }

    public LayoutNode getParent() {
        return parent;
    }

    public String getKey() {
        return key;
    }

    public String getNodeType() {
        return nodeType;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public String getProperties() {
        return properties;
    }
}