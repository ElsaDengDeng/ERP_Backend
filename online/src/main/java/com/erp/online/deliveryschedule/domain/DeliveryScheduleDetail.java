package com.erp.online.deliveryschedule.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.erp.online.processinginstruction.domain.ProcessingInstructionDetail;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "E_DeliveryScheduleDetail")
public class DeliveryScheduleDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DeliveryScheduleDetail_ID")
    private Long id;

    @Column(name = "DeliveryScheduleDetail_LineNo")
    private Integer lineNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DeliverySchedule_ID", nullable = false)
    private DeliverySchedule deliverySchedule;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ProcessingInstructionDetail_ID", nullable = false)
    private ProcessingInstructionDetail processingInstructionDetail;

    @Column(name = "DeliveryScheduleDetail_Quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "DeliveryScheduleDetail_UnitCode")
    private String unitCode;

    @Column(name = "ProductionReportDetail_Remarks", length = 500)
    private String remarks;

    @Column(name = "DeliveryScheduleDetail_CreatedAt", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "DeliveryScheduleDetail_UpdateAt", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "DeliveryScheduleDetail_CreatedBy")
    private String createdBy;

    @Column(name = "DeliveryScheduleDetail_UpdateBy")
    private String updatedBy;

    protected DeliveryScheduleDetail() {
    }

    public DeliveryScheduleDetail(Integer lineNo, ProcessingInstructionDetail processingInstructionDetail,
            BigDecimal scheduledQuantity, String unitCode, String detailRemarks, String userId) {
        this.lineNo = lineNo;
        this.processingInstructionDetail = processingInstructionDetail;
        this.quantity = scheduledQuantity;
        this.unitCode = unitCode;
        this.remarks = detailRemarks;

        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        this.createdBy = userId;
        this.updatedBy = userId;
    }

    void assignDeliverySchedule(DeliverySchedule deliverySchedule) {
        this.deliverySchedule = deliverySchedule;
    }

    public Integer getLineNo() {
        return lineNo;
    }

    public ProcessingInstructionDetail getProcessingInstructionDetail() {
        return processingInstructionDetail;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnitCode() {
        return unitCode;
    }

    public BigDecimal getScheduledQuantity() {
        return quantity;
    }

    public String getDetailRemarks() {
        return remarks;
    }

    public Long getId() {
        return id;
    }

}
