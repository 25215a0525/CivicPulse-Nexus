package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "approvals")
public class Approval {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "application_id")
    private MunicipalApplication application;
    @Column(nullable = false, length = 30)
    private String decision;
    @Column(length = 2000)
    private String remarks;
    @Column(length = 100)
    private String administrator;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    public Approval() {}
    @PrePersist void prePersist() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public MunicipalApplication getApplication() { return application; } public void setApplication(MunicipalApplication application) { this.application = application; }
    public String getDecision() { return decision; } public void setDecision(String decision) { this.decision = decision; }
    public String getRemarks() { return remarks; } public void setRemarks(String remarks) { this.remarks = remarks; }
    public String getAdministrator() { return administrator; } public void setAdministrator(String administrator) { this.administrator = administrator; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
