package com.erp.online.estimateSampleRequest.domain;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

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
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "E_EstimateSampleRequestDetail", uniqueConstraints = {
        @UniqueConstraint(name = "UQ_EstimateSampleRequestDetail_LineNo", columnNames = { "EstimateSampleRequest_ID",
                "EstimateSampleRequestDetail_LineNo" }) })
public class EstimateSampleRequestDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EstimateSampleRequestDetail_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "EstimateSampleRequest_ID", nullable = false)
    private EstimateSampleRequest request;

    @Column(name = "EstimateSampleRequestDetail_LineNo")
    private Integer lineNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "Product_ID", nullable = false)
    private Product product;

    @Column(name = "EstimateSampleRequestDetail_RequestQuantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal requestQuantity;

    @Column(name = "EstimateSampleRequestDetail_SampleQuantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal sampleQuantity;

    @Column(name = "EstimateSampleRequestDetail_UnitCode", nullable = false)
    private String unitCode;

    @Column(name = "EstimateSampleRequestDetail_TargetUnitPrice", nullable = false, precision = 18, scale = 4)
    private BigDecimal targetUnitPrice;

    @Column(name = "EstimateSampleRequestDetail_Specification")
    private String specification;

    @Column(name = "EstimateSampleRequestDetail_CreatedAt")
    private OffsetDateTime createdAt;

    @Column(name = "EstimateSampleRequestDetail_CreatedBy")
    private String createdBy;

    @Column(name = "EstimateSampleRequestDetail_UpdateAt")
    private OffsetDateTime updateAt;

    @Column(name = "EstimateSampleRequestDetail_UpdateBy")
    private String updateBy;

    protected EstimateSampleRequestDetail() {
    }

    public EstimateSampleRequestDetail(Integer lineNo, Product product, BigDecimal requestQuantity,
            BigDecimal sampleQuantity, String unitCode, BigDecimal targetUnitPrice, String specification,
            String userId) {
        if (lineNo == null || lineNo <= 0) {
            throw new IllegalArgumentException("行番号は1以上にしてください。");
        }
        if (requestQuantity == null || requestQuantity.signum() <= 0) {
            throw new IllegalArgumentException("見積依頼数量は0より大きい値にしてください。");
        }
        if (sampleQuantity == null || sampleQuantity.signum() < 0) {
            throw new IllegalArgumentException("サンプル数量は0以上にしてください。");
        }
        if (targetUnitPrice != null && targetUnitPrice.signum() < 0) {
            throw new IllegalArgumentException("希望単価は0以上にしてください。");
        }
        this.lineNo = lineNo;
        this.product = product;
        this.requestQuantity = requestQuantity;
        this.sampleQuantity = sampleQuantity;
        this.unitCode = unitCode;
        this.targetUnitPrice = targetUnitPrice;
        this.specification = specification;

        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.createdBy = userId;
        this.updateAt = now;
        this.updateBy = userId;
    }

    void assignRequest(EstimateSampleRequest request) {
        if (this.request != null && this.request != request) {
            throw new IllegalArgumentException("別の依頼書に紐付いた明細は追加できません。");
        }

        this.request = request;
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

    public BigDecimal getRequestQuantity() {
        return requestQuantity;
    }

    public BigDecimal getSampleQuantity() {
        return sampleQuantity;
    }

    public String getUnitCode() {
        return unitCode;
    }

    public BigDecimal getTargetUnitPrice() {
        return targetUnitPrice;
    }

    public String getSpecification() {
        return specification;
    }

}
