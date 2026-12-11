package com.erp.online.estimateSampleRequest.domain;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.erp.online.master.domain.Project;
import com.erp.online.master.domain.Supplier;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "E_EstimateSampleRequest", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_EstimateSampleRequest_No", columnNames = "EstimateSampleRequest_No") })
public class EstimateSampleRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EstimateSampleRequest_ID")
    private Long id;

    @Column(name = "EstimateSampleRequest_No", nullable = false, length = 30)
    private String requestNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Project_ID", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Supplier_ID", nullable = false)
    private Supplier supplier;

    @Column(name = "EstimateSampleRequest_Date")
    private LocalDate requestDate;

    @Column(name = "EstimateSampleRequest_DueDate")
    private LocalDate dueDate;

    @Column(name = "EstimateSampleRequest_TypeCode")
    private String typeCode;

    @Column(name = "EstimateSampleRequest_StatusCode", nullable = false)
    private String statusCode;

    @Column(name = "EstimateSampleRequest_Remarks")
    private String remarks;

    @Column(name = "EstimateSampleRequest_CreatedAt")
    private OffsetDateTime createdAt;

    @Column(name = "EstimateSampleRequest_CreatedBy")
    private String createdBy;

    @Column(name = "EstimateSampleRequest_UpdateAt")
    private OffsetDateTime updateAt;

    @Column(name = "EstimateSampleRequest_UpdateBy")
    private String updateBy;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo ASC")
    private List<EstimateSampleRequestDetail> details = new ArrayList<>();

    protected EstimateSampleRequest() {
    }

    public EstimateSampleRequest(String requestNo, Project project, Supplier supplier, LocalDate requestDate,
            LocalDate dueDate, String typeCode, String statusCode, String remarks, String userId) {
        validateDates(requestDate, dueDate);

        this.requestNo = requestNo;
        this.project = project;
        this.supplier = supplier;
        this.requestDate = requestDate;
        this.dueDate = dueDate;
        this.typeCode = typeCode;
        this.statusCode = statusCode;
        this.remarks = remarks;

        OffsetDateTime now = OffsetDateTime.now();

        this.createdAt = now;
        this.createdBy = userId;
        this.updateAt = now;
        this.updateBy = userId;
    }

    public void addDetail(EstimateSampleRequestDetail detail) {
        if (detail == null) {
            throw new IllegalArgumentException("明細は必須です。");
        }

        boolean duplicated = details.stream().anyMatch(existing -> existing.getLineNo().equals(detail.getLineNo()));

        if (duplicated) {
            throw new IllegalArgumentException("重複した行番号が存在します。");
        }

        detail.assignRequest(this);
        details.add(detail);
    }

    public List<EstimateSampleRequestDetail> getDetails() {
        return Collections.unmodifiableList(details);
    }
    private static void validateDates(LocalDate requestDate, LocalDate dueDate) {

        if (requestDate == null) {
            throw new IllegalArgumentException("依頼日は必須です。");
        }

        if (dueDate != null && dueDate.isBefore(requestDate)) {
            throw new IllegalArgumentException("回答希望日は依頼日以降にしてください。");
        }
    }

    public Long getId() {
        return id;
    }

    public String getRequestNo() {
        return requestNo;
    }

    public Project getProject() {
        return project;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public LocalDate getRequestDate() {
        return requestDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public String getTypeCode() {
        return typeCode;
    }

    public String getStatusCode() {
        return statusCode;
    }

    public String getRemarks() {
        return remarks;
    }

}
