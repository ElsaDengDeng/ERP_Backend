package com.erp.online.accounting.journal.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "E_AccountingAuditLog")
public class AccountingAuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AccountingAuditLog_ID")
    private Long id;
    @Column(name = "TargetType", length = 30, updatable = false)
    private String targetType = "JOURNAL";
    @Column(name = "TargetID", updatable = false)
    private Long targetId;
    @Column(name = "ActionCode", length = 30, updatable = false)
    private String actionCode;
    @org.hibernate.annotations.Nationalized
    @Column(name = "ExecutedBy", length = 100, updatable = false)
    private String actor;
    @Column(name = "ExecutedAt", updatable = false)
    private OffsetDateTime executedAt;
    @org.hibernate.annotations.Nationalized
    @Column(name = "ChangeData", columnDefinition = "nvarchar(max)", updatable = false)
    private String changeData;
    @org.hibernate.annotations.Nationalized
    @Column(name = "Reason", length = 500, updatable = false)
    private String reason;
    @Column(name = "TraceID", updatable = false)
    private UUID traceId;
    @Column(name = "AccountingEvent_ID", updatable = false)
    private Long eventId;

    protected AccountingAuditLog() {
    }

    public AccountingAuditLog(Long target, String action, String actor, OffsetDateTime now, String json, String reason,
            UUID trace, Long eventId) {
        this.targetId = target;
        this.actionCode = action;
        this.actor = actor;
        this.executedAt = now;
        this.changeData = json;
        this.reason = reason;
        this.traceId = trace;
        this.eventId = eventId;
    }
}
