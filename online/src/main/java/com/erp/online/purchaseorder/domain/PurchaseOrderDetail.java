package com.erp.online.purchaseorder.domain;

import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequestDetail;
import com.erp.online.master.domain.Product;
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
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "E_PurchaseOrderDetail")
public class PurchaseOrderDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PurchaseOrderDetail_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "PurchaseOrder_ID", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "PurchaseOrderDetail_LineNo", nullable = false)
    private Integer lineNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Product_ID", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "EstimateSampleRequestDetail_ID")
    private EstimateSampleRequestDetail sampleRequestDetail;

    @Column(name = "PurchaseOrderDetail_OrderedQuantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal orderedQuantity;

    @Column(name = "PurchaseOrderDetail_UnitCode", length = 10)
    private String unitCode;

    @Column(name = "PurchaseOrderDetail_UnitPrice", nullable = false, precision = 18, scale = 4)
    private BigDecimal unitPrice;

    @Column(name = "PurchaseOrderDetail_RequestedDeliveryDate")
    private LocalDate requestedDeliveryDate;

    @Column(name = "PurchaseOrderDetail_Remarks", length = 500)
    private String remarks;

    @Column(name = "PurchaseOrderDetail_CreatedAt")
    private OffsetDateTime createdAt;

    @Column(name = "PurchaseOrderDetail_CreatedBy")
    private String createdBy;

    @Column(name = "PurchaseOrderDetail_UpdateAt")
    private OffsetDateTime updateAt;

    @Column(name = "PurchaseOrderDetail_UpdateBy")
    private String updateBy;

    protected PurchaseOrderDetail() {
    }

    public PurchaseOrderDetail(Integer lineNo, Product product, BigDecimal orderedQuantity, String unitCode,
            BigDecimal unitPrice, LocalDate requestedDeliveryDate, String remarks, String userId) {
        this.lineNo = lineNo;
        this.product = product;
        this.orderedQuantity = orderedQuantity;
        this.unitCode = unitCode;
        this.unitPrice = unitPrice;
        this.requestedDeliveryDate = requestedDeliveryDate;
        this.remarks = remarks;

        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updateAt = now;
        this.createdBy = userId;
        this.updateBy = userId;
    }

    void assignPurchaseOrder(PurchaseOrder purchaseOrder) {
        this.purchaseOrder = purchaseOrder;
    }

    public void linkSampleRequestDetail(EstimateSampleRequestDetail source) {
        if (source == null) {
            throw new IllegalArgumentException("元依頼明細は必須です。");
        }

        if (sampleRequestDetail != null) {
            throw new IllegalArgumentException("元依頼明細は設定済みです。");
        }

        if (!product.getId().equals(source.getProduct().getId())) {
            throw new IllegalArgumentException("発注明細と依頼明細の製品が一致しません。");
        }

        sampleRequestDetail = source;
    }

    public Long getId() {
        return id;
    }

    public Integer getLineNo() {
        return lineNo;
    }

    public Product getProduct() {
        return product;
    }

    public EstimateSampleRequestDetail getSampleRequestDetail() {
        return sampleRequestDetail;
    }

    public BigDecimal getOrderedQuantity() {
        return orderedQuantity;
    }

    public String getUnitCode() {
        return unitCode;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public LocalDate getRequestedDeliveryDate() {
        return requestedDeliveryDate;
    }

    public String getRemarks() {
        return remarks;
    }

}
