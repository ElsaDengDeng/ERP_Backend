package com.erp.online.metadata.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity 
@Table (name = "F_LayoutDefinition")
public class LayoutDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LayoutDefinition_ID")
    private Long id;

    @Column(name = "LayoutDefinition_LayoutCode", nullable = false, length = 100)
    private String layoutCode;

    @Column(name = "LayoutDefinition_LayoutName", nullable = false, length = 200)
    private String layoutName;

    @Column(name = "LayoutDefinition_BusinessType", nullable = false, length = 100)
    private String businessType;

    @Column(name = "LayoutDefinition_VersionNo", nullable = false)
    private Integer versionNo;

    @Column(name = "LayoutDefinition_Active", nullable = false)
    private Boolean active;

    @Column(name = "LayoutDefinition_Description")
    private String description;

    protected LayoutDefinition() {

    }

    public Long getId() {
        return id;
    }

    public String getLayoutCode() {
        return layoutCode;
    }

    public String getLayoutName() {
        return layoutName;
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
}
