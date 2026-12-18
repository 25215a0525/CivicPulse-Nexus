package com.civicpulse.welfare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "disbursement_outbox",
    indexes = @Index(name = "idx_disbursement_outbox_pending", columnList = "published_at,next_attempt_at"))
public class DisbursementOutbox {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "disbursement_id", nullable = false, unique = true)
    private Long disbursementId;

    @Column(nullable = false, length = 120)
    private String messageKey;

    @Column(nullable = false, length = 8000)
    private String payload;

    @Column(nullable = false)
    private Integer attempts = 0;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "next_attempt_at", nullable = false)
    private LocalDateTime nextAttemptAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected DisbursementOutbox() {}

    public DisbursementOutbox(Long disbursementId, String messageKey, String payload) {
        this.disbursementId = disbursementId;
        this.messageKey = messageKey;
        this.payload = payload;
        this.attempts = 0;
        this.nextAttemptAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getDisbursementId() { return disbursementId; }
    public String getMessageKey() { return messageKey; }
    public String getPayload() { return payload; }
    public Integer getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
    public LocalDateTime getNextAttemptAt() { return nextAttemptAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void markPublished(LocalDateTime time) {
        this.publishedAt = time;
        this.lastError = null;
    }

    public void markFailed(String error, LocalDateTime retryAt) {
        this.attempts++;
        this.lastError = error.length() > 1000 ? error.substring(0, 1000) : error;
        this.nextAttemptAt = retryAt;
    }
}
