package com.civicpulse.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "domain_event_outbox",
    uniqueConstraints = @UniqueConstraint(name = "uk_domain_event_key", columnNames = "event_key"),
    indexes = @Index(name = "idx_domain_event_outbox_pending", columnList = "published_at,next_attempt_at"))
public class DomainEventOutbox {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_key", nullable = false, unique = true, length = 160)
    private String eventKey;

    @Column(nullable = false, length = 120)
    private String topic;

    @Column(name = "message_key", nullable = false, length = 160)
    private String messageKey;

    @Column(nullable = false, length = 4000)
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

    protected DomainEventOutbox() {}

    public DomainEventOutbox(String eventKey, String topic, String messageKey, String payload) {
        this.eventKey = eventKey;
        this.topic = topic;
        this.messageKey = messageKey;
        this.payload = payload;
        this.nextAttemptAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getEventKey() { return eventKey; }
    public String getTopic() { return topic; }
    public String getMessageKey() { return messageKey; }
    public String getPayload() { return payload; }
    public Integer getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
    public LocalDateTime getNextAttemptAt() { return nextAttemptAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    public void markPublished(LocalDateTime time) {
        publishedAt = time;
        lastError = null;
    }

    public void markFailed(String error, LocalDateTime retryAt) {
        attempts++;
        lastError = error.length() > 1000 ? error.substring(0, 1000) : error;
        nextAttemptAt = retryAt;
    }
}
