package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "service_applications")
public class ServiceApplication {
    @Id @Column(name = "application_id", length = 32)
    private String id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "citizen_id", nullable = false)
    private Citizen citizen;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false)
    private CitizenService service;
    @Column(nullable = false, length = 30)
    private String status;
    @Column(length = 2000)
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    public ServiceApplication() {}
    public String getId() { return id; }
    public void setId(String value) { id = value; }
    public Citizen getCitizen() { return citizen; }
    public void setCitizen(Citizen value) { citizen = value; }
    public CitizenService getService() { return service; }
    public void setService(CitizenService value) { service = value; }
    public String getStatus() { return status; }
    public void setStatus(String value) { status = value; }
    public String getNotes() { return notes; }
    public void setNotes(String value) { notes = value; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime value) { createdAt = value; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime value) { updatedAt = value; }
}
