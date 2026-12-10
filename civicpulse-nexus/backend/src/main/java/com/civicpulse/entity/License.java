package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "licenses", uniqueConstraints = @UniqueConstraint(name = "uk_license_number", columnNames = "license_number"))
public class License {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "license_number", nullable = false, length = 32)
    private String licenseNumber;
    @ManyToOne(optional = false)
    @JoinColumn(name = "business_id")
    private Business business;
    @Column(nullable = false, length = 100)
    private String licenseType;
    private LocalDate issueDate;
    private LocalDate expiryDate;
    @Column(nullable = false, length = 30)
    private String status = "Pending";
    public License() {}
    public Long getId() { return id; }
    public String getLicenseNumber() { return licenseNumber; } public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }
    public Business getBusiness() { return business; } public void setBusiness(Business business) { this.business = business; }
    public String getLicenseType() { return licenseType; } public void setLicenseType(String licenseType) { this.licenseType = licenseType; }
    public LocalDate getIssueDate() { return issueDate; } public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public LocalDate getExpiryDate() { return expiryDate; } public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public String getStatus() { return status; } public void setStatus(String status) { this.status = status; }
}
