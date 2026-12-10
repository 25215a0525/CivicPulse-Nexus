package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "escalations")
public class Escalation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "grievance_id", nullable = false)
    private Grievance grievance;
    @Column(nullable = false)
    private Integer level;
    @Column(nullable = false, length = 1000)
    private String reason;
    @Column(nullable = false, length = 100)
    private String responsibleOfficer;
    @Column(nullable = false)
    private LocalDateTime escalatedAt;
    protected Escalation() {}
    public Escalation(Grievance grievance, Integer level, String reason, String responsibleOfficer, LocalDateTime escalatedAt) {
        this.grievance = grievance; this.level = level; this.reason = reason; this.responsibleOfficer = responsibleOfficer; this.escalatedAt = escalatedAt;
    }
    public Long getId() { return id; }
    public String getGrievanceId() { return grievance.getId(); }
    public Integer getLevel() { return level; }
    public String getReason() { return reason; }
    public String getResponsibleOfficer() { return responsibleOfficer; }
    public LocalDateTime getEscalatedAt() { return escalatedAt; }
}
