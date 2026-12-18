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
import org.springframework.scheduling.annotation.Scheduled;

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
        if (request.expiryDate() != null && request.issueDate() != null && request.expiryDate().isBefore(request.issueDate()))
            throw new IllegalArgumentException("Permit expiry date cannot be before its issue date.");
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
        if (!List.of("Submitted", "Under Verification", "Pending Approval", "Renewal Required").contains(permit.getStatus()))
            throw new IllegalStateException("Permit cannot be approved from status: " + permit.getStatus());
        permit.setStatus("Approved"); permit.setIssueDate(LocalDate.now());
        if (permit.getExpiryDate() == null) permit.setExpiryDate(LocalDate.now().plusYears(1));
        return PermitResponse.from(permits.save(permit));
    }
    @Transactional
    public PermitResponse renew(Long id) {
        Permit permit = permits.findById(id).orElseThrow(() -> new EntityNotFoundException("Permit not found: " + id));
        if (!List.of("Approved", "Expired", "Renewal Required").contains(permit.getStatus()))
            throw new IllegalStateException("Only approved, expired or renewal-required permits can be renewed.");
        permit.setStatus("Approved"); permit.setIssueDate(LocalDate.now());
        permit.setExpiryDate(LocalDate.now().plusYears(1));
        return PermitResponse.from(permits.save(permit));
    }

    @Scheduled(cron = "0 15 0 * * *")
    @Transactional
    public void expirePermits() {
        LocalDate today = LocalDate.now();
        for (Permit permit : permits.findAll()) {
            if (permit.getExpiryDate() != null && permit.getExpiryDate().isBefore(today)
                && "Approved".equals(permit.getStatus())) {
                permit.setStatus("Expired");
                permits.save(permit);
            }
        }
    }
}
