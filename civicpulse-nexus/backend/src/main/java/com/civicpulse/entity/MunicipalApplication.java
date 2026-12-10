package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "municipal_applications", indexes = {
    @Index(name = "idx_application_status", columnList = "status"),
    @Index(name = "idx_application_citizen", columnList = "citizen_id")
})
public class MunicipalApplication {
    @Id @Column(length = 32)
    private String id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "citizen_id")
    private Citizen citizen;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id")
    private CitizenService service;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
    @Column(nullable = false, length = 30)
    private String status = "Submitted";
    @Column(nullable = false, length = 30)
    private String workflowStage = "Submitted";
    @Column(length = 2000)
    private String description;
    @Column(length = 200)
    private String applicantName;
    @Column(length = 20)
    private String mobile;
    @Column(length = 160)
    private String email;
    @Column(length = 400)
    private String address;
    private Integer ward;
    private LocalDate applicationDate;
    @Column(length = 200)
    private String childName;
    private LocalDate childDateOfBirth;
    @Column(length = 100)
    private String businessName;
    @Column(length = 100)
    private String permitType;
    @Column(length = 2000)
    private String remarks;
    @Column(nullable = false)
    private boolean sample = false;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public MunicipalApplication() {}
    @PrePersist void prePersist() { if (createdAt == null) createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void preUpdate() { updatedAt = LocalDateTime.now(); }

    public String getId() { return id; } public void setId(String id) { this.id = id; }
    public Citizen getCitizen() { return citizen; } public void setCitizen(Citizen citizen) { this.citizen = citizen; }
    public CitizenService getService() { return service; } public void setService(CitizenService service) { this.service = service; }
    public Department getDepartment() { return department; } public void setDepartment(Department department) { this.department = department; }
    public String getStatus() { return status; } public void setStatus(String status) { this.status = status; }
    public String getWorkflowStage() { return workflowStage; } public void setWorkflowStage(String workflowStage) { this.workflowStage = workflowStage; }
    public String getDescription() { return description; } public void setDescription(String description) { this.description = description; }
    public String getApplicantName() { return applicantName; } public void setApplicantName(String applicantName) { this.applicantName = applicantName; }
    public String getMobile() { return mobile; } public void setMobile(String mobile) { this.mobile = mobile; }
    public String getEmail() { return email; } public void setEmail(String email) { this.email = email; }
    public String getAddress() { return address; } public void setAddress(String address) { this.address = address; }
    public Integer getWard() { return ward; } public void setWard(Integer ward) { this.ward = ward; }
    public LocalDate getApplicationDate() { return applicationDate; } public void setApplicationDate(LocalDate applicationDate) { this.applicationDate = applicationDate; }
    public String getChildName() { return childName; } public void setChildName(String childName) { this.childName = childName; }
    public LocalDate getChildDateOfBirth() { return childDateOfBirth; } public void setChildDateOfBirth(LocalDate childDateOfBirth) { this.childDateOfBirth = childDateOfBirth; }
    public String getBusinessName() { return businessName; } public void setBusinessName(String businessName) { this.businessName = businessName; }
    public String getPermitType() { return permitType; } public void setPermitType(String permitType) { this.permitType = permitType; }
    public String getRemarks() { return remarks; } public void setRemarks(String remarks) { this.remarks = remarks; }
    public boolean isSample() { return sample; } public void setSample(boolean sample) { this.sample = sample; }
    public LocalDateTime getCreatedAt() { return createdAt; } public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; } public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
