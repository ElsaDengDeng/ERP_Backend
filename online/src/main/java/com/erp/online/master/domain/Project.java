package com.erp.online.master.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.time.LocalDate;


@Entity
@Table(name = "M_Project")
public class Project {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Project_ID")
    private Long id;

    @Column(name = "Project_No", nullable = false, length = 50)
    private String code;

    @Column(name = "Project_Name", nullable = false, length = 200)
    private String name;

    @Column(name = "Customer_ID", nullable = false)
    private Long customerId;

    @Column(name = "Project_StatusCode", nullable = false, length = 30)
    private String statusCode;

    @Column(name = "Project_StartDate", nullable = false)
    private LocalDate startDate;

    @Column(name = "Project_TargetCompletionDate", nullable = false)
    private LocalDate targetCompletionDate;

    @Column(name = "Project_Description", nullable = false, length = 500)
    private String description;

    @Column(name = "Project_CreatedAt", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "Project_CreatedBy", nullable = false, length = 100)
    private String createdBy;

    @Column(name = "Project_UpdateAt", nullable = false)
    private OffsetDateTime updateAt;

    @Column(name = "Project_UpdateBy", nullable = false, length = 100)
    private String updateBy;


    protected Project() {
    }

    public Project(
        String code,
        String name,
        Long customerId,
        String statusCode,
        LocalDate startDate,
        LocalDate targetCompletionDate,
        String description,
        String userId
    ) {
        this.code = code;
        this.name = name;
        this.customerId = customerId;
        this.statusCode = statusCode;
        this.startDate = startDate;
        this.targetCompletionDate = targetCompletionDate;
        this.description = description;
        

        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updateAt = now;
        this.createdBy = userId;
        this.updateBy = userId;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getStatusCode() {
        return statusCode;
    }

    public LocalDate getStartDate() {
        return startDate;
    }
            
    public LocalDate getTargetCompletionDate() {
        return targetCompletionDate;
    }

    public String getDescription() {
        return description;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public OffsetDateTime getUpdateAt() {
        return updateAt;
    }

    public String getUpdateBy() {
        return updateBy;
    }

}
