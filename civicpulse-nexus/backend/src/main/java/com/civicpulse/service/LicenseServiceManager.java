package com.civicpulse.service;

import com.civicpulse.dto.LicenseRequest;
import com.civicpulse.dto.LicenseResponse;
import com.civicpulse.entity.Business;
import com.civicpulse.entity.License;
import com.civicpulse.repository.BusinessRepository;
import com.civicpulse.repository.CitizenRepository;
import com.civicpulse.repository.LicenseRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

@Service
public class LicenseServiceManager {
    private final LicenseRepository licenses;
    private final BusinessRepository businesses;
    private final CitizenRepository citizens;
    public LicenseServiceManager(LicenseRepository licenses, BusinessRepository businesses, CitizenRepository citizens) {
        this.licenses = licenses; this.businesses = businesses; this.citizens = citizens;
    }
    @Transactional(readOnly = true)
    public List<LicenseResponse> list() { return licenses.findAll().stream().map(LicenseResponse::from).toList(); }
    @Transactional
    public LicenseResponse create(LicenseRequest request) {
        var owner = citizens.findById(request.ownerCitizenId()).orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + request.ownerCitizenId()));
        LocalDate issueDate = request.issueDate() == null ? LocalDate.now() : request.issueDate();
        LocalDate expiryDate = request.expiryDate() == null ? issueDate.plusYears(1) : request.expiryDate();
        if (expiryDate.isBefore(issueDate))
            throw new IllegalArgumentException("License expiry date cannot be before its issue date.");
        Business business = new Business(owner, request.businessName(), owner.getAddress(), owner.getWardNumber());
        business = businesses.save(business);
        License license = new License();
        license.setBusiness(business); license.setLicenseType(request.licenseType());
        license.setIssueDate(issueDate);
        license.setExpiryDate(expiryDate);
        license.setStatus(request.status() == null ? "Pending" : request.status());
        license.setLicenseNumber("LIC-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        return LicenseResponse.from(licenses.save(license));
    }
    @Transactional
    public LicenseResponse renew(Long id) {
        License license = licenses.findById(id).orElseThrow(() -> new EntityNotFoundException("License not found: " + id));
        if (!List.of("Active", "Expiring Soon", "Expired", "Renewal Required").contains(license.getStatus()))
            throw new IllegalStateException("License cannot be renewed from status: " + license.getStatus());
        license.setIssueDate(LocalDate.now()); license.setExpiryDate(LocalDate.now().plusYears(1)); license.setStatus("Active");
        return LicenseResponse.from(licenses.save(license));
    }

    @Scheduled(cron = "0 30 0 * * *")
    @Transactional
    public void expireLicenses() {
        LocalDate today = LocalDate.now();
        for (License license : licenses.findAll()) {
            if (license.getExpiryDate() == null) continue;
            if (license.getExpiryDate().isBefore(today) && List.of("Active", "Expiring Soon").contains(license.getStatus())) {
                license.setStatus("Expired");
            } else if (!license.getExpiryDate().isBefore(today)
                && !license.getExpiryDate().isAfter(today.plusDays(30))
                && "Active".equals(license.getStatus())) {
                license.setStatus("Expiring Soon");
            }
            licenses.save(license);
        }
    }
}
