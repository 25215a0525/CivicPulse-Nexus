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
    @Column(nullable = false)
    private LocalDateTime createdAt;
    protected GrievanceHistory() {}
    public GrievanceHistory(Grievance grievance, String title, String description, String status, LocalDateTime createdAt) {
        this.grievance = grievance; this.title = title; this.description = description; this.status = status; this.createdAt = createdAt;
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
