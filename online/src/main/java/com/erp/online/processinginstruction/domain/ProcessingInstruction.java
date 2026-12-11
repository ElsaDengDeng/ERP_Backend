package com.erp.online.processinginstruction.domain;

import com.erp.online.master.domain.Factory;
import com.erp.online.purchaseorder.domain.PurchaseOrder;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(
    name = "E_ProcessingInstruction",
    uniqueConstraints = @UniqueConstraint(
        name = "UQ_ProcessingInstruction_No",
        columnNames = "ProcessingInstruction_No"
    )
)
public class ProcessingInstruction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ProcessingInstruction_ID")
    private Long id;

    @Column(name = "ProcessingInstruction_No", nullable = false, length = 30)
    private String instructionNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PurchaseOrder_ID", nullable = false)
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Factory_ID", nullable = false)
    private Factory factory;

    @Column(name = "ProcessingInstruction_Date")
    private LocalDate instructionDate;

    @Column(name = "ProcessingInstruction_PlannedStartDate")
    private LocalDate plannedStartDate;


    @Column(name = "ProcessingInstruction_PlannedEndDate")
    private LocalDate plannedEndDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "ProcessingInstruction_StatusCode", length = 30, nullable = false)
    private ProcessingInstructionStatus  status;

    @Column(name = "ProcessingInstruction_Remarks")
    private String remarks;

    @OneToMany(mappedBy = "processingInstruction", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo ASC")
    private List<ProcessingInstructionDetail> details = new ArrayList<>();

    @Column(name = "ProcessingInstruction_CreatedAt", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "ProcessingInstruction_CreatedBy")
    private String createdBy;

    @Column(name = "ProcessingInstruction_UpdateAt", nullable = false)
    private OffsetDateTime updateAt;

    @Column(name = "ProcessingInstruction_UpdateBy")
    private String updateBy;

    protected ProcessingInstruction() {
    }

    public ProcessingInstruction(
        String instructionNo,
        PurchaseOrder purchaseOrder,
        Factory factory,
        LocalDate instructionDate,
        LocalDate plannedStartDate,
        LocalDate plannedEndDate,
        String remarks,
        String userId
    ) {
        this.instructionNo = instructionNo;
        this.purchaseOrder = purchaseOrder;
        this.factory = factory;
        this.instructionDate = instructionDate;
        this.plannedStartDate = plannedStartDate;
        this.plannedEndDate = plannedEndDate;
        this.remarks = remarks;

        this.status =
            ProcessingInstructionStatus.PROCESSING_INSTRUCTION;

        OffsetDateTime now = OffsetDateTime.now();

        this.createdAt = now;
        this.updateAt = now;
        this.createdBy = userId;
        this.updateBy = userId;
    }

    public void addDetail(
        ProcessingInstructionDetail detail
    ) {
        detail.assignProcessingInstruction(this);
        details.add(detail);
    }

    public Long getId() {
        return id;
    }

    public String getInstructionNo() {
        return instructionNo;
    }

    public PurchaseOrder getPurchaseOrder() {
        return purchaseOrder;
    }

    public Factory getFactory() {
        return factory;
    }

    public LocalDate getInstructionDate() {
        return instructionDate;
    }

    public LocalDate getPlannedStartDate() {
        return plannedStartDate;
    }

    public LocalDate getPlannedEndDate() {
        return plannedEndDate;
    }

    public ProcessingInstructionStatus getStatus() {
        return status;
    }

    public String getRemarks() {
        return remarks;
    }

    public List<ProcessingInstructionDetail> getDetails() {
        return Collections.unmodifiableList(details);
    }

}
