package com.erp.online.metadata.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "F_FieldDefinition")
public class FieldDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "FieldDefinition_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "LayoutDefinition_ID", nullable = false)
    private LayoutDefinition layoutDefinition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "LayoutNode_ID")
    private LayoutNode layoutNode;

    @Column(name = "FieldDefinition_FieldKey", nullable = false, length = 100)
    private String fieldKey;

    @Column(name = "FieldDefinition_FieldName", nullable = false, length = 200)
    private String fieldName;

    @Column(name = "FieldDefinition_BindingPath", nullable = false, length = 300)
    private String bindingPath;

    @Column(name = "FieldDefinition_DataType", nullable = false, length = 30)
    private String dataType;

    @Column(name = "FieldDefinition_InputMode", nullable = false, length = 30)
    private String inputMode;

    @Column(name = "FieldDefinition_HighlightType", nullable = false, length = 30)
    private String highlightType;

    @Column(name = "FieldDefinition_Visible", nullable = false)
    private Boolean visible;

    @Column(name = "FieldDefinition_DisplayOrder", nullable = false)
    private Integer displayOrder;

    @Column(name = "FieldDefinition_Properties", length = 500)
    private String properties;

    protected FieldDefinition() {
    }

    public Long getId() {
        return id;
    }

    public LayoutNode getLayoutNode() {
        return layoutNode;
    }

    public String getFieldKey() {
        return fieldKey;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getDataType() {
        return dataType;
    }

    public String getInputMode() {
        return inputMode;
    }

    public String getHighlightType() {
        return highlightType;
    }

    public Boolean getVisible() {
        return visible;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public String getProperties() {
        return properties;
    }
}