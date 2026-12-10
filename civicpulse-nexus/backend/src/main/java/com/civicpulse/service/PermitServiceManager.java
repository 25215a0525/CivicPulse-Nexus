package com.civicpulse.service;

import com.civicpulse.dto.PermitRequest;
import com.civicpulse.dto.PermitResponse;
import com.civicpulse.entity.Permit;
import com.civicpulse.repository.MunicipalApplicationRepository;
import com.civicpulse.repository.PermitRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermitServiceManager {
    private final PermitRepository permits;
    private final MunicipalApplicationRepository applications;
    public PermitServiceManager(PermitRepository permits, MunicipalApplicationRepository applications) {
        this.permits = permits; this.applications = applications;
    }
    @Transactional(readOnly = true)
    public List<PermitResponse> list() { return permits.findAll().stream().map(PermitResponse::from).toList(); }
    @Transactional
    public PermitResponse create(PermitRequest request) {
        var app = applications.findById(request.applicationId()).orElseThrow(() -> new EntityNotFoundException("Application not found: " + request.applicationId()));
        Permit permit = new Permit();
        permit.setApplication(app); permit.setPermitType(request.permitType()); permit.setBusinessName(request.businessName());
        permit.setStatus(request.status() == null ? "Submitted" : request.status());
        permit.setIssueDate(request.issueDate()); permit.setExpiryDate(request.expiryDate());
        permit.setIssuedBy("Municipal Corporation");
        permit.setPermitNumber("PMT-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        return PermitResponse.from(permits.save(permit));
    }
    @Transactional
    public PermitResponse approve(Long id) {
        Permit permit = permits.findById(id).orElseThrow(() -> new EntityNotFoundException("Permit not found: " + id));
        if (permit.getApplication() == null) throw new IllegalStateException("Permit must be linked to an application.");
        permit.setStatus("Approved"); permit.setIssueDate(LocalDate.now());
        if (permit.getExpiryDate() == null) permit.setExpiryDate(LocalDate.now().plusYears(1));
        return PermitResponse.from(permits.save(permit));
    }
    @Transactional
    public PermitResponse renew(Long id) {
        Permit permit = permits.findById(id).orElseThrow(() -> new EntityNotFoundException("Permit not found: " + id));
        permit.setStatus("Approved"); permit.setIssueDate(LocalDate.now());
        permit.setExpiryDate(LocalDate.now().plusYears(1));
        return PermitResponse.from(permits.save(permit));
    }
}
