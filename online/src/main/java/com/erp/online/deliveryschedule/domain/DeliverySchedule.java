package com.erp.online.deliveryschedule.domain;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import com.erp.online.processinginstruction.domain.ProcessingInstruction;
import com.erp.online.purchaseorder.domain.PurchaseOrder;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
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

@Entity
@Table(name = "E_DeliverySchedule")
public class DeliverySchedule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DeliverySchedule_ID")
    private Long id;

    @Column(name = "DeliverySchedule_No")
    private String scheduleNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ProcessingInstruction_ID", nullable = false)
    private ProcessingInstruction processingInstruction;

    @Column(name = "DeliverySchedule_Date")
    private LocalDate scheduleDate;

    @Column(name = "DeliverySchedule_DestinationName")
    private String destinationName;

    @Column(name = "DeliverySchedule_DestinationAddress")
    private String destinationAddress;

    @Enumerated(EnumType.STRING)
    @Column(name = "DeliverySchedule_Status", length = 30, nullable = false)
    private DeliveryScheduleStatus status;

    @Column(name = "DeliverySchedule_Remarks")
    private String remarks;

    @OneToMany(mappedBy = "deliverySchedule", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo ASC")
    private List<DeliveryScheduleDetail> details = new ArrayList<>();

    @Column(name = "DeliverySchedule_CreatedAt", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "DeliverySchedule_UpdateAt", nullable = false)
    private OffsetDateTime updateAt;

    @Column(name = "DeliverySchedule_UpdateBy")
    private String updateBy;

    @Column(name = "DeliverySchedule_CreatedBy")
    private String createdBy;

    protected DeliverySchedule() {
    }

    public DeliverySchedule(String scheduleNo, ProcessingInstruction processingInstruction, LocalDate scheduleDate,
            String destinationName, String destinationAddress, String remarks, String userId) {
        this.scheduleNo = scheduleNo;
        this.processingInstruction = processingInstruction;
        this.scheduleDate = scheduleDate;
        this.destinationName = destinationName;
        this.destinationAddress = destinationAddress;
        this.remarks = remarks;

        this.status = DeliveryScheduleStatus.PLANNED;

        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updateAt = now;
        this.createdBy = userId;
        this.updateBy = userId;
    }

    public void addDetail(DeliveryScheduleDetail detail) {
        detail.assignDeliverySchedule(this);
        details.add(detail);
    }

    public void cancel(String userId) {
        status = DeliveryScheduleStatus.CANCELLED;
    }

    public List<DeliveryScheduleDetail> getDetails() {
        return details;
    }

    public Long getId() {
        return id;
    }

    public String getDeliveryScheduleNo() {
        return scheduleNo;
    }

    public ProcessingInstruction getProcessingInstruction() {
        return processingInstruction;
    }

    public LocalDate getScheduleDate() {
        return scheduleDate;
    }

    public String getDestinationName() {
        return destinationName;
    }

    public String getDestinationAddress() {
        return destinationAddress;
    }

    public DeliveryScheduleStatus getStatus() {
        return status;
    }

    public String getRemarks() {
        return remarks;
    }
}
