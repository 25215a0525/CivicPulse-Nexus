package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "permits", uniqueConstraints = @UniqueConstraint(name = "uk_permit_number", columnNames = "permit_number"))
public class Permit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "permit_number", nullable = false, length = 32)
    private String permitNumber;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id", unique = true)
    private MunicipalApplication application;
    @Column(nullable = false, length = 100)
    private String permitType;
    @Column(length = 100)
    private String businessName;
    @Column(nullable = false, length = 30)
    private String status = "Draft";
    private LocalDate issueDate;
    private LocalDate expiryDate;
    @Column(length = 100)
    private String issuedBy;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    public Permit() {}
    @PrePersist void prePersist() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public String getPermitNumber() { return permitNumber; } public void setPermitNumber(String permitNumber) { this.permitNumber = permitNumber; }
    public MunicipalApplication getApplication() { return application; } public void setApplication(MunicipalApplication application) { this.application = application; }
    public String getPermitType() { return permitType; } public void setPermitType(String permitType) { this.permitType = permitType; }
    public String getBusinessName() { return businessName; } public void setBusinessName(String businessName) { this.businessName = businessName; }
    public String getStatus() { return status; } public void setStatus(String status) { this.status = status; }
    public LocalDate getIssueDate() { return issueDate; } public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public LocalDate getExpiryDate() { return expiryDate; } public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public String getIssuedBy() { return issuedBy; } public void setIssuedBy(String issuedBy) { this.issuedBy = issuedBy; }
}
