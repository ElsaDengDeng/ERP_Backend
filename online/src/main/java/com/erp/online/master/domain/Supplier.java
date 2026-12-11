package com.erp.online.master.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "M_Supplier")
public class Supplier {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Supplier_ID")
    private Long id;

    @Column(name = "Supplier_Code")
    private String code;

    @Column(name = "Supplier_Name")
    private String name;

    @Column(name = "Supplier_ShortName")
    private String shortName;

    @Column(name = "Supplier_PostalCode")
    private String postalCode;

    @Column(name = "Supplier_Address")
    private String address;

    @Column(name = "Supplier_Phone")
    private String phone;

    @Column(name = "Supplier_Email")
    private String email;

    @Column(name = "Supplier_Active")
    private Boolean active;

    @Column(name = "Supplier_CreatedAt")
    private OffsetDateTime createdAt;

    @Column(name = "Supplier_CreatedBy")
    private String createdBy;

    @Column(name = "Supplier_UpdateAt")
    private OffsetDateTime updatedAt;

    @Column(name = "Supplier_UpdateBy")
    private String updatedBy;


    protected Supplier() {
    }

    public Supplier(
        String code,
        String name,
        String shortName,
        String postalCode,
        String address,
        String phone,
        String email,
        Boolean active,
        String userId
    ) {
        this.code = code;
        this.name = name;
        this.shortName = shortName;
        this.postalCode = postalCode;
        this.address = address;
        this.phone = phone;
        this.email = email;
        this.active = active;
        
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.createdBy = userId;
        this.updatedAt = now;
        this.updatedBy = userId;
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

    public String getShortName() {
        return shortName;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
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
    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }
    public String getUpdatedBy() {
        return updatedBy;
    }
}
