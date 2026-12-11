package com.erp.online.master.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;



@Entity
@Table(name = "M_Factory")
public class Factory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Factory_ID")
    private Long id;

    @Column(name = "Factory_Code")
    private String code;

    @Column(name = "Factory_Name")
    private String name;

    @Column(name = "Factory_CountryCode")
    private String countryCode;

    @Column(name = "Factory_Address")
    private String address;

    @Column(name = "Factory_Active")
    private Boolean active;

    @Column(name = "Factory_CreatedAt")
    private OffsetDateTime createdAt;

    @Column(name = "Factory_CreatedBy")
    private String createdBy;

    @Column(name = "Factory_UpdateAt")
    private OffsetDateTime updatedAt;

    @Column(name = "Factory_UpdateBy")
    private String updatedBy;

    protected Factory() {
    }

    public Factory(
        String code,
        String name,
        String countryCode,
        String address,
        Boolean active,
        String userId
    ) {
        this.code = code;
        this.name = name;
        this.countryCode = countryCode;
        this.address = address;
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

    public String getCountryCode() {
        return countryCode;
    }

    public String getAddress() {
        return address;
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
