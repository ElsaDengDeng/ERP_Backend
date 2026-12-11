package com.erp.online.master.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;


@Entity
@Table(name = "M_Product")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Product_ID")
    private Long id;

    @Column(name = "Product_Code", nullable = false, length = 50)
    private String code;

    @Column(name = "Product_Name", nullable = false, length = 200)
    private String name;

    @Column(name = "Product_StyleNo", nullable = false, length = 50)
    private String styleNo;

    @Column(name = "Product_CategoryCode", nullable = false, length = 30)
    private String categoryCode;

    @Column(name = "Product_DefaultUnitCode", nullable = false, length = 10)
    private String defaultUnitCode;

    @Column(name = "Product_Sku", nullable = false, length = 30)
    private String sku;

    @Column(name = "Product_SkuColor", nullable = false, length = 30)
    private String skuColor;

    @Column(name = "Product_SkuSize", nullable = false, length = 30)
    private String skuSize;

    @Column(name = "Product_Active", nullable = false, length = 10)
    private Boolean active;

    @Column(name = "Product_CreatedAt", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "Product_CreatedBy", nullable = false, length = 100)
    private String createdBy;

    @Column(name = "Product_UpdateAt", nullable = false)
    private OffsetDateTime updateAt;

    @Column(name = "Product_UpdateBy", nullable = false, length = 100)
    private String updateBy;

    protected Product() {
    }

    public Product(
        String code,
        String name,
        String styleNo,
        String categoryCode,
        String defaultUnitCode,
        String sku,
        String skuColor,
        String skuSize,
        Boolean active,
        String userId
    ) {
        this.code = code;
        this.name = name;
        this.styleNo = styleNo;
        this.categoryCode = categoryCode;
        this.defaultUnitCode = defaultUnitCode;
        this.sku = sku;
        this.skuColor = skuColor;
        this.skuSize = skuSize;
        this.active = active;
        
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.createdBy = userId;
        this.updateAt = now;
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

    public String getStyleNo() {
        return styleNo;
    }
    public String getCategoryCode() {
        return categoryCode;
    }
    public String getDefaultUnitCode() {
        return defaultUnitCode;
    }
    public String getSku() {
        return sku;
    }
    public String getSkuColor() {
        return skuColor;
    }
    public String getSkuSize() {
        return skuSize;
    }
    public Boolean getActive() {
        return active;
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
