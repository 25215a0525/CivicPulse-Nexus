package com.civicpulse.reporting.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "reporting_events",
    uniqueConstraints = @UniqueConstraint(name = "uk_reporting_event_key", columnNames = "event_key"))
public class ReportingEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_key", nullable = false, length = 240)
    private String eventKey;

    @Column(name = "event_type", nullable = false, length = 80)
    private String eventType;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Column(length = 120)
    private String department;

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "within_sla")
    private Boolean withinSla;

    @Column(name = "resolution_hours")
    private Long resolutionHours;

    @CreationTimestamp
    @Column(name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt;

    protected ReportingEvent() {}

    public ReportingEvent(String eventKey, String eventType, LocalDateTime occurredAt,
                          String department, BigDecimal amount, Boolean withinSla, Long resolutionHours) {
        this.eventKey = eventKey;
        this.eventType = eventType;
        this.occurredAt = occurredAt;
        this.department = department;
        this.amount = amount;
        this.withinSla = withinSla;
        this.resolutionHours = resolutionHours;
    }

    public UUID getId() { return id; }
    public String getEventKey() { return eventKey; }
    public String getEventType() { return eventType; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public String getDepartment() { return department; }
    public BigDecimal getAmount() { return amount; }
    public Boolean getWithinSla() { return withinSla; }
    public Long getResolutionHours() { return resolutionHours; }
    public LocalDateTime getReceivedAt() { return receivedAt; }
}
