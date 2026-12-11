package com.erp.online.processinginstruction.domain;

import com.erp.online.purchaseorder.domain.PurchaseOrderDetail;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "E_ProcessingInstructionDetail")
public class ProcessingInstructionDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ProcessingInstructionDetail_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ProcessingInstruction_ID", nullable = false)
    private ProcessingInstruction processingInstruction;

    @Column(name = "ProcessingInstructionDetail_LineNo")
    private Integer lineNo;
    
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PurchaseOrderDetail_ID", nullable = false)
    private PurchaseOrderDetail purchaseOrderDetail;

    @Column(name = "ProcessingInstructionDetail_ProcessCode", nullable = false)
    private String processCode;

    @Column(name = "ProcessingInstructionDetail_Quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal instructionQuantity;

    @Column(name = "ProcessingInstructionDetail_UnitCode", nullable = false)
    private String unitCode;

    @Column(name = "ProcessingInstructionDetail_Sepcification")
    private String specification;

    @Column(name = "ProcessingInstructionDetail_CreatedAt")
    private OffsetDateTime createdAt;

    @Column(name = "ProcessingInstructionDetail_CreatedBy")
    private String createdBy;

    @Column(name = "ProcessingInstructionDetail_UpdateAt")
    private OffsetDateTime updateAt;


    @Column(name = "ProcessingInstructionDetail_UpdateBy")
    private String updateBy;

    protected ProcessingInstructionDetail() {
    }

    public ProcessingInstructionDetail(
        Integer lineNo,
        PurchaseOrderDetail purchaseOrderDetail,
        String processCode,
        BigDecimal instructionQuantity,
        String unitCode,
        String specification,
        String userId
    ) {
        this.lineNo = lineNo;
        this.purchaseOrderDetail = purchaseOrderDetail;
        this.processCode = processCode;
        this.instructionQuantity = instructionQuantity;
        this.unitCode = unitCode;
        this.specification = specification;
        
        OffsetDateTime now = OffsetDateTime.now();

        this.createdAt = now;
        this.createdBy = userId;
        this.updateAt = now;
        this.updateBy = userId;
    }

    void assignProcessingInstruction(
        ProcessingInstruction processingInstruction
    ) {
        this.processingInstruction =
            processingInstruction;
    }

    public Long getId() {
        return id;
    }

    public Integer getLineNo() {
        return lineNo;
    }

    public PurchaseOrderDetail getPurchaseOrderDetail() {
        return purchaseOrderDetail;
    }

    public String getProcessCode() {
        return processCode;
    }

    public BigDecimal getInstructionQuantity() {
        return instructionQuantity;
    }

    public String getUnitCode() {
        return unitCode;
    }

    public String getSpecification() {
        return specification;
    }


}
