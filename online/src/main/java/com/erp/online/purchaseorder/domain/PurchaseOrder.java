package com.erp.online.purchaseorder.domain;

import com.erp.online.master.domain.Project;
import com.erp.online.master.domain.Supplier;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "E_PurchaseOrder", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_PurchaseOrder_No", columnNames = "PurchaseOrder_No") })
public class PurchaseOrder {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PurchaseOrder_ID")
    private Long id;

    @Column(name = "PurchaseOrder_No", nullable = false, length = 30)
    private String purchaseOrderNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Project_ID", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Supplier_ID", nullable = false)
    private Supplier supplier;

    @Column(name = "PurchaseOrder_Date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "PurchaseOrder_CurrencyCode", nullable = false, length = 3)
    private String currencyCode;

    @Convert(converter = PurchaseOrderStatusConverter.class)
    @Column(name = "PurchaseOrder_StatusCode", nullable = false, length = 30)
    private PurchaseOrderStatus status;

    @Column(name = "PurchaseOrder_PaymentTermCode", nullable = false, length = 30)
    private String paymentTermCode;

    @Column(name = "PurchaseOrder_DeliveryTermCode", nullable = false, length = 30)
    private String deliveryTermCode;

    @Column(name = "PurchaseOrder_Remarks", length = 500)
    private String remarks;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo ASC")
    private List<PurchaseOrderDetail> details = new ArrayList<>();

    @Column(name = "PurchaseOrder_CreatedAt", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "PurchaseOrder_CreatedBy", nullable = false, length = 100)
    private String createdBy;

    @Column(name = "PurchaseOrder_UpdateAt", nullable = false)
    private OffsetDateTime updateAt;

    @Column(name = "PurchaseOrder_UpdateBy", length = 100)
    private String updateBy;

    protected PurchaseOrder() {
    }

    public PurchaseOrder(String purchaseOrderNo, Project project, Supplier supplier, LocalDate orderDate,
            String currencyCode, String paymentTermCode, String deliveryTermCode, String remarks, String userId) {
        this.purchaseOrderNo = purchaseOrderNo;
        this.project = project;
        this.supplier = supplier;
        this.orderDate = orderDate;
        this.currencyCode = currencyCode;
        this.paymentTermCode = paymentTermCode;
        this.deliveryTermCode = deliveryTermCode;
        this.remarks = remarks;

        this.status = PurchaseOrderStatus.ORDER_CREATED;

        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updateAt = now;
        this.createdBy = userId;
        this.updateBy = userId;
    }

    public void addDetail(PurchaseOrderDetail detail) {
        detail.assignPurchaseOrder(this);
        this.details.add(detail);
    }

    public void approve(String userId) {
        if (status != PurchaseOrderStatus.ORDER_CREATED) {
            throw new IllegalArgumentException("ORDER_CREATEDの製品発注のみ承認できます。");
        }

        if (details.isEmpty()) {
            throw new IllegalArgumentException("発注明細が存在しません。");
        }

        this.status = PurchaseOrderStatus.ORDER_APPROVED;
        this.updateBy = userId;
        this.updateAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getPurchaseOrderNo() {
        return purchaseOrderNo;
    }

    public Project getProject() {
        return project;
    }

    public Supplier getSupplier() {
        return supplier;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public PurchaseOrderStatus getStatus() {
        return status;
    }

    public String getPaymentTermCode() {
        return paymentTermCode;
    }

    public String getDeliveryTermCode() {
        return deliveryTermCode;
    }

    public String getRemarks() {
        return remarks;
    }

    public List<PurchaseOrderDetail> getDetails() {
        return Collections.unmodifiableList(details);
    }
}
