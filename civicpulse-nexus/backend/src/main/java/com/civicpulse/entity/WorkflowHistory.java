package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "workflow_history")
public class WorkflowHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private MunicipalApplication application;
    @Column(nullable = false, length = 100)
    private String stage;
    @Column(nullable = false, length = 30)
    private String action;
    @Column(length = 2000)
    private String remarks;
    @Column(length = 100)
    private String actedBy;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    public WorkflowHistory() {}
    public WorkflowHistory(MunicipalApplication application, String stage, String action, String remarks, String actedBy) {
        this.application = application; this.stage = stage; this.action = action; this.remarks = remarks; this.actedBy = actedBy; this.createdAt = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public String getStage() { return stage; }
    public String getAction() { return action; }
    public String getRemarks() { return remarks; }
    public String getActedBy() { return actedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
