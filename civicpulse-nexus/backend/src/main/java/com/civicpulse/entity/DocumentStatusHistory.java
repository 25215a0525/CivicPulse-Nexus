package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "document_status_history")
public class DocumentStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "document_id")
    private ApplicationDocument document;
    @Column(nullable = false, length = 30)
    private String status;
    @Column(length = 2000)
    private String reason;
    @Column(length = 100)
    private String actor;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    public DocumentStatusHistory() {}
    public DocumentStatusHistory(ApplicationDocument document, String status, String reason, String actor) {
        this.document = document;
        this.status = status;
        this.reason = reason;
        this.actor = actor;
        this.createdAt = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public ApplicationDocument getDocument() { return document; }
    public String getStatus() { return status; }
    public String getReason() { return reason; }
    public String getActor() { return actor; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
