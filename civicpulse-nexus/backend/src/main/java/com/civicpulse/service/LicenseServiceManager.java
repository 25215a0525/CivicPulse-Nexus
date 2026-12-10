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
        Business business = new Business(owner, request.businessName(), owner.getAddress(), owner.getWardNumber());
        business = businesses.save(business);
        License license = new License();
        license.setBusiness(business); license.setLicenseType(request.licenseType());
        license.setIssueDate(request.issueDate() == null ? LocalDate.now() : request.issueDate());
        license.setExpiryDate(request.expiryDate() == null ? LocalDate.now().plusYears(1) : request.expiryDate());
        license.setStatus(request.status() == null ? "Pending" : request.status());
        license.setLicenseNumber("LIC-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        return LicenseResponse.from(licenses.save(license));
    }
    @Transactional
    public LicenseResponse renew(Long id) {
        License license = licenses.findById(id).orElseThrow(() -> new EntityNotFoundException("License not found: " + id));
        license.setIssueDate(LocalDate.now()); license.setExpiryDate(LocalDate.now().plusYears(1)); license.setStatus("Active");
        return LicenseResponse.from(licenses.save(license));
    }
}
