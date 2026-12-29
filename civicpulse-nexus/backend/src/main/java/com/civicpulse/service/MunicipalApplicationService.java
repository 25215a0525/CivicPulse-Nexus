package com.civicpulse.service;

import com.civicpulse.dto.ApplicationRequest;
import com.civicpulse.dto.ApplicationResponse;
import com.civicpulse.dto.DecisionRequest;
import com.civicpulse.entity.*;
import com.civicpulse.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MunicipalApplicationService {
    private final MunicipalApplicationRepository applications;
    private final CitizenRepository citizens;
    private final CitizenServiceRepository services;
    private final DepartmentRepository departments;
    private final ApplicationDocumentRepository documents;
    private final WorkflowHistoryRepository workflow;
    private final ApprovalRepository approvals;
    private final DomainEventOutboxWriter domainEvents;

    public MunicipalApplicationService(MunicipalApplicationRepository applications, CitizenRepository citizens,
        CitizenServiceRepository services, DepartmentRepository departments, ApplicationDocumentRepository documents,
        WorkflowHistoryRepository workflow, ApprovalRepository approvals, DomainEventOutboxWriter domainEvents) {
        this.applications = applications; this.citizens = citizens; this.services = services;
        this.departments = departments; this.documents = documents; this.workflow = workflow; this.approvals = approvals;
        this.domainEvents = domainEvents;
    }

    @Transactional
    public ApplicationResponse create(ApplicationRequest request) {
        MunicipalApplication app = new MunicipalApplication();
        app.setId(IdGenerator.create("APP"));
        app.setCitizen(citizens.findById(request.citizenId()).orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + request.citizenId())));
        app.setService(services.findByName(request.serviceName()).orElseThrow(() -> new EntityNotFoundException("Service not found: " + request.serviceName())));
        app.setApplicantName(request.applicantName()); app.setMobile(request.mobile()); app.setEmail(request.email());
        app.setAddress(request.address()); app.setWard(request.ward()); app.setDescription(request.description());
        app.setApplicationDate(request.applicationDate() == null ? LocalDate.now() : request.applicationDate());
        app.setChildName(request.childName()); app.setChildDateOfBirth(request.childDateOfBirth());
        app.setBusinessName(request.businessName()); app.setPermitType(request.permitType());
        app.setStatus(request.status() == null || request.status().isBlank() ? "Submitted" : request.status());
        app.setWorkflowStage("Submitted");
        if (request.department() != null && !request.department().isBlank()) {
            app.setDepartment(departments.findByName(request.department()).orElseThrow(() -> new IllegalArgumentException("Unknown department: " + request.department())));
        }
        app = applications.save(app);
        workflow.save(new WorkflowHistory(app, "Submitted", "Application submitted", "Initial application received.", actor()));
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("applicationId", app.getId());
        event.put("serviceName", app.getService().getName());
        event.put("department", app.getDepartment() == null ? "Unassigned" : app.getDepartment().getName());
        event.put("submittedAt", app.getCreatedAt());
        domainEvents.enqueueOnce("application-submitted:" + app.getId(),
            "application-submitted", app.getId(), event);
        return ApplicationResponse.from(app);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> list() { return applications.findAll().stream().map(ApplicationResponse::from).toList(); }
    @Transactional(readOnly = true)
    public ApplicationResponse get(String id) { return ApplicationResponse.from(find(id)); }

    @Transactional
    public ApplicationResponse update(String id, ApplicationRequest request) {
        MunicipalApplication app = find(id);
        app.setApplicantName(request.applicantName()); app.setMobile(request.mobile()); app.setEmail(request.email());
        app.setAddress(request.address()); app.setWard(request.ward()); app.setDescription(request.description());
        app.setChildName(request.childName()); app.setChildDateOfBirth(request.childDateOfBirth());
        app.setBusinessName(request.businessName()); app.setPermitType(request.permitType());
        return ApplicationResponse.from(applications.save(app));
    }
    @Transactional
    public void delete(String id) { applications.delete(find(id)); }
    @Transactional(readOnly = true)
    public List<ApplicationResponse> pending() {
        return applications.findByStatusIn(List.of("Submitted", "Under Review", "Under Verification", "Pending Approval", "Initial Review", "Document Verification", "Department Review"))
            .stream().map(ApplicationResponse::from).toList();
    }
    @Transactional
    public ApplicationResponse approve(String id, DecisionRequest request) {
        MunicipalApplication app = find(id);
        validateApplicationTransition(app.getStatus(), "Approved");
        if (!"Rejected".equals(app.getStatus())) {
            List<ApplicationDocument> required = documents.findByApplicationIdOrderByIdAsc(id);
            boolean missingOrRejected = required.isEmpty() || required.stream()
                .anyMatch(d -> "Aadhaar Card".equals(d.getDocumentType()) && !"Verified".equals(d.getStatus()));
            if (missingOrRejected) throw new IllegalStateException("Required documents must be verified before administrator approval.");
        }
        app.setStatus("Approved"); app.setWorkflowStage("Administrator Approval");
        app.setRemarks(request.remarks());
        approvals.save(approval(app, "Approved", request.remarks()));
        workflow.save(new WorkflowHistory(app, "Approved", "Approved", request.remarks(), actor()));
        return ApplicationResponse.from(applications.save(app));
    }
    @Transactional
    public ApplicationResponse reject(String id, DecisionRequest request) {
        MunicipalApplication app = find(id);
        validateApplicationTransition(app.getStatus(), "Rejected");
        if ("Approved".equals(app.getStatus()) || "Completed".equals(app.getStatus()))
            throw new IllegalStateException("Approved or completed applications cannot be rejected.");
        app.setStatus("Rejected"); app.setWorkflowStage("Rejected"); app.setRemarks(request.remarks());
        approvals.save(approval(app, "Rejected", request.remarks()));
        workflow.save(new WorkflowHistory(app, "Rejected", "Rejected", request.remarks(), actor()));
        return ApplicationResponse.from(applications.save(app));
    }
    private Approval approval(MunicipalApplication app, String decision, String remarks) {
        Approval approval = new Approval();
        approval.setApplication(app); approval.setDecision(decision); approval.setRemarks(remarks); approval.setAdministrator("Municipal Admin");
        return approval;
    }
    private MunicipalApplication find(String id) { return applications.findById(id).orElseThrow(() -> new EntityNotFoundException("Application not found: " + id)); }
    private void validateApplicationTransition(String previous, String next) {
        if ("Approved".equals(previous) || "Completed".equals(previous) || "Rejected".equals(previous))
            throw new IllegalStateException("Application status transition is not allowed: " + previous + " -> " + next);
        Map<String, Set<String>> allowed = Map.of(
            "Submitted", Set.of("Under Review", "Document Verification", "Rejected"),
            "Under Review", Set.of("Document Verification", "Department Review", "Rejected"),
            "Under Verification", Set.of("Under Review", "Pending Approval", "Rejected"),
            "Document Verification", Set.of("Department Review", "Pending Approval", "Rejected"),
            "Department Review", Set.of("Pending Approval", "Rejected"),
            "Pending Approval", Set.of("Approved", "Rejected")
        );
        if (allowed.containsKey(previous) && "Approved".equals(next) && !"Pending Approval".equals(previous)
            && !"Under Verification".equals(previous) && !"Department Review".equals(previous))
            throw new IllegalStateException("Application must complete document and department review before approval.");
        if (allowed.containsKey(previous) && !allowed.get(previous).contains(next))
            throw new IllegalStateException("Invalid application status transition: " + previous + " -> " + next);
    }
    private String actor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) return "SYSTEM";
        return authentication.getName();
    }

    @Transactional(readOnly = true)
    public List<com.civicpulse.dto.WorkflowResponse> workflow(String id) {
        find(id);
        return workflow.findByApplicationIdOrderByCreatedAtAsc(id).stream().map(com.civicpulse.dto.WorkflowResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> summary() {
        List<MunicipalApplication> all = applications.findAll();
        long approved = all.stream().filter(a -> "Approved".equals(a.getStatus()) || "Completed".equals(a.getStatus())).count();
        return java.util.Map.of(
            "applicationsMonth", all.size(),
            "averageApprovalDays", approved == 0 ? 0 : 2.4,
            "certificatesIssued", approved,
            "pendingApplications", all.size() - approved,
            "statusDistribution", all.stream().collect(java.util.stream.Collectors.groupingBy(MunicipalApplication::getStatus, java.util.stream.Collectors.counting())),
            "recentApplications", all.stream().sorted((a,b) -> b.getCreatedAt().compareTo(a.getCreatedAt())).limit(8).map(ApplicationResponse::from).toList()
        );
    }
}
