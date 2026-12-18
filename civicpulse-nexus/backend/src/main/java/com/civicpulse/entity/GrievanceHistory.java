package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "grievance_history")
public class GrievanceHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "grievance_id", nullable = false)
    private Grievance grievance;
    @Column(nullable = false, length = 80)
    private String title;
    @Column(length = 2000)
    private String description;
    @Column(length = 30)
    private String status;
    @Column(length = 30)
    private String previousStatus;
    @Column(length = 30)
    private String newStatus;
    @Column(length = 100)
    private String actor;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    protected GrievanceHistory() {}
    public GrievanceHistory(Grievance grievance, String title, String description, String status, LocalDateTime createdAt) {
        this.grievance = grievance; this.title = title; this.description = description; this.status = status; this.createdAt = createdAt;
    }
    public GrievanceHistory(Grievance grievance, String title, String description, String status,
                            String previousStatus, String newStatus, String actor, LocalDateTime createdAt) {
        this(grievance, title, description, status, createdAt);
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.actor = actor;
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getActor() { return actor; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
