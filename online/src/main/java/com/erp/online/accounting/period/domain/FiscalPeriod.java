package com.erp.online.accounting.period.domain;

import java.time.LocalDate;
import java.time.OffsetDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;

@Entity
@Table(name = "M_FiscalPeriod")
public class FiscalPeriod {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "FiscalPeriod_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "FiscalYear_ID", nullable = false)
    private FiscalYear fiscalYear;

    @Column(name = "PeriodNo")
    private Short periodNo;

    @Column(name = "Name")
    private String name;

    @Column(name = "StartDate")
    private LocalDate startDate;

    @Column(name = "EndDate")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status")
    private FiscalPeriodStatus status;

    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(name = "VersionNo", columnDefinition = "rowversion", length = 8, insertable = false, updatable = false)
    private byte[] versionNo;

    @Column(name = "CreatedAt")
    private OffsetDateTime createdAt;

    @Column(name = "UpdatedAt")
    private OffsetDateTime updatedAt;

    @Column(name = "CreatedBy")
    private String createdBy;

    @Column(name = "UpdatedBy")
    private String updatedBy;

    protected FiscalPeriod() {
    }

    public FiscalPeriod(FiscalYear fiscalYear, Short periodNo, String name, LocalDate startDate, LocalDate endDate,
            String userId) {
        this.fiscalYear = fiscalYear;
        this.periodNo = periodNo;
        this.name = name;
        this.startDate = startDate;
        this.endDate = endDate;
        this.status = FiscalPeriodStatus.OPEN;

        OffsetDateTime now = OffsetDateTime.now();

        this.createdAt = now;
        this.updatedAt = now;
        this.createdBy = userId;
        this.updatedBy = userId;
    }

    public Long getId() {
        return id;
    }

    public FiscalYear getFiscalYear() {
        return fiscalYear;
    }

    public Short getPeriodNo() {
        return periodNo;
    }

    public String getName() {
        return name;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public FiscalPeriodStatus getStatus() {
        return status;
    }

    public byte[] getVersionNo() {
        return versionNo;
    }

}
