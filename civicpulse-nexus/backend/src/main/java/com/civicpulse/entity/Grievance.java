package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "grievances")
public class Grievance {
    @Id @Column(name = "grievance_id", length = 32)
    private String id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "citizen_id", nullable = false)
    private Citizen citizen;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
    @Column(nullable = false, length = 40)
    private String category;
    @Column(nullable = false, length = 2000)
    private String description;
    @Column(nullable = false, length = 240)
    private String location;
    @Column(nullable = false, length = 20)
    private String severity;
    @Column(nullable = false, length = 24)
    private String status;
    private LocalDate slaDeadline;
    @Column(nullable = false)
    private Integer escalationLevel = 1;
    @Column(length = 2000)
    private String resolutionDetails;
    @Column(length = 40)
    private String eta;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime assignedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;
    @Column(nullable = false)
    private boolean sample = false;

    public Grievance() {}
    public String getId() { return id; }
    public void setId(String value) { id = value; }
    public Citizen getCitizen() { return citizen; }
    public void setCitizen(Citizen value) { citizen = value; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department value) { department = value; }
    public String getCategory() { return category; }
    public void setCategory(String value) { category = value; }
    public String getDescription() { return description; }
    public void setDescription(String value) { description = value; }
    public String getLocation() { return location; }
    public void setLocation(String value) { location = value; }
    public String getSeverity() { return severity; }
    public void setSeverity(String value) { severity = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public LocalDate getSlaDeadline() { return slaDeadline; }
    public void setSlaDeadline(LocalDate value) { slaDeadline = value; }
    public Integer getEscalationLevel() { return escalationLevel; }
    public void setEscalationLevel(Integer value) { escalationLevel = value; }
    public String getResolutionDetails() { return resolutionDetails; }
    public void setResolutionDetails(String value) { resolutionDetails = value; }
    public String getEta() { return eta; }
    public void setEta(String value) { eta = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { updatedAt = value; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime value) { assignedAt = value; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime value) { resolvedAt = value; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime value) { closedAt = value; }
    public boolean isSample() { return sample; }
    public void setSample(boolean value) { sample = value; }
}
