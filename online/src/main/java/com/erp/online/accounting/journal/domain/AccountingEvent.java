package com.erp.online.accounting.journal.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;
import static com.erp.online.accounting.journal.domain.RuleViolation.require;

@Entity
@Table(name = "E_AccountingEvent")
public class AccountingEvent {
    public enum Status {
        PENDING, PROCESSING, SUCCEEDED, FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AccountingEvent_ID")
    private Long id;

    @Column(name = "SourceType", length = 30, updatable = false)
    private String sourceType = "JOURNAL";

    @Column(name = "SourceID", updatable = false)
    private Long sourceId;

    @Column(name = "EventType", length = 30, updatable = false)
    private String eventType = "POST";

    @Column(name = "EventVersion", updatable = false)
    private long eventVersion;
    
    @Column(name = "RequestKey", updatable = false)
    private UUID requestKey;
    
    @Column(name = "TraceID", updatable = false)
    private UUID traceId;

    @org.hibernate.annotations.Nationalized
    @Column(name = "RequestedBy", length = 100, updatable = false)
    private String requestedBy;

    @Column(name = "CreatedAt", updatable = false)
    private OffsetDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "StatusCode", length = 20)
    private Status status = Status.PENDING;

    @Column(name = "Attempts")
    private int attempts;

    @Column(name = "ProcessedAt")
    private OffsetDateTime processedAt;

    @org.hibernate.annotations.Nationalized
    @Column(name = "ErrorMessage", length = 1000)
    private String error;
    
    @Version
    @Column(name = "LockVersion")
    private long lockVersion;

    protected AccountingEvent() {
    }

    public static AccountingEvent pending(Journal j, UUID key, UUID trace, String actor, OffsetDateTime now) {
        var e = new AccountingEvent();
        e.sourceId = j.id();
        e.eventVersion = j.revision();
        e.requestKey = key;
        e.traceId = trace;
        e.requestedBy = actor;
        e.createdAt = now;
        return e;
    }

    public void begin(long expectedLockVersion) {
        require(lockVersion == expectedLockVersion, "EVENT_CHANGED", "転記イベントは別処理で更新されています。");
        require(status == Status.PENDING || status == Status.FAILED, "EVENT_STATE", "このイベントは再実行できません。");
        attempts++;
        status = Status.PROCESSING;
        error = null;
        processedAt = null;
    }

    public void success(OffsetDateTime now) {
        status = Status.SUCCEEDED;
        processedAt = now;
        error = null;
    }

    public boolean failIfCurrent(long expectedVersion, String error, OffsetDateTime now) {
        if (lockVersion != expectedVersion || status == Status.SUCCEEDED)
            return false;
        status = Status.FAILED;
        attempts++;
        processedAt = now;
        this.error = error == null ? "UNKNOWN" : error.substring(0, Math.min(1000, error.length()));
        return true;
    }

    public Long id() {
        return id;
    }

    public Long sourceId() {
        return sourceId;
    }

    public long eventVersion() {
        return eventVersion;
    }

    public long lockVersion() {
        return lockVersion;
    }

    public Status status() {
        return status;
    }

    public UUID traceId() {
        return traceId;
    }

    public UUID requestKey() {
        return requestKey;
    }

    public String requestedBy() {
        return requestedBy;
    }

    public com.erp.online.accounting.journal.application.dto.JournalModels.EventView view() {
        return new com.erp.online.accounting.journal.application.dto.JournalModels.EventView(id, sourceId, eventVersion,
                status.name(), attempts, error, requestKey);
    }
}
