package com.erp.online.workflow.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "F_WorkflowDefinition")
public class WorkflowDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "WorkflowDefinition_ID")
    private Long id;

    @Column(name = "WorkflowDefinition_WorkflowCode", nullable = false, length = 100)
    private String code;

    @Column(name = "WorkflowDefinition_WorkflowName", nullable = false, length = 200)
    private String name;

    @Column(name = "WorkflowDefinition_BusinessType", nullable = false, length = 100)
    private String businessType;

    @Column(name = "WorkflowDefinition_VersionNo", nullable = false, length = 100)
    private Integer versionNo;

    @Column(name = "WorkflowDefinition_Active", nullable = false)
    private Boolean active;

    @Column(name = "WorkflowDefinition_Description", nullable = false, length = 100)
    private String description;

    protected WorkflowDefinition() {
    }

    public Long getId() {
        return id;
    }

    public String getWorkflowCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getBusinessType() {
        return businessType;
    }

    public Integer getVersionNo() {
        return versionNo;
    }

    public Boolean getActive() {
        return active;
    }

    public String getDescription() {
        return description;
    }

    public static WorkflowDefinition create(String code, String name, String businessType, int versionNo,
            String description) {

        WorkflowDefinition definition = new WorkflowDefinition();
        definition.code = code;
        definition.name = name;
        definition.businessType = businessType;
        definition.versionNo = versionNo;
        definition.active = true;
        definition.description = description;

        return definition;
    }

}
