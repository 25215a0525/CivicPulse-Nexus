package com.civicpulse.service;

import com.civicpulse.dto.*;
import com.civicpulse.entity.*;
import com.civicpulse.repository.*;
import java.time.Duration;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GrievanceServiceManager {
    private final GrievanceRepository grievances;
    private final CitizenRepository citizens;
    private final DepartmentRepository departments;
    private final GrievanceHistoryRepository history;
    private final EscalationRepository escalations;
    private final DomainEventOutboxWriter domainEvents;

    public GrievanceServiceManager(GrievanceRepository grievances, CitizenRepository citizens, DepartmentRepository departments,
                                   GrievanceHistoryRepository history, EscalationRepository escalations,
                                   DomainEventOutboxWriter domainEvents) {
        this.grievances = grievances; this.citizens = citizens; this.departments = departments;
        this.history = history; this.escalations = escalations; this.domainEvents = domainEvents;
    }
    @Transactional
    public GrievanceResponse create(GrievanceRequest request) {
        LocalDateTime now = LocalDateTime.now();
        validateTransition(null, request.status());
        validateResolution(request.status(), request.resolutionDetails());
        Grievance grievance = new Grievance();
        grievance.setId(IdGenerator.create("GRV"));
        grievance.setCitizen(citizen(request.citizenId()));
        apply(grievance, request, true);
        grievance.setCreatedAt(now); grievance.setUpdatedAt(now);
        if (grievance.getDepartment() != null) grievance.setAssignedAt(now);
        if ("Resolved".equals(grievance.getStatus())) grievance.setResolvedAt(now);
        if ("Closed".equals(grievance.getStatus())) grievance.setClosedAt(now);
        grievance = grievances.save(grievance);
        addHistory(grievance, "Grievance submitted", "Citizen grievance registered.",
            grievance.getStatus(), null, grievance.getStatus(), "CITIZEN_PORTAL", now);
        enqueueFiledEvent(grievance, now);
        return GrievanceResponse.from(grievance);
    }
    @Transactional(readOnly = true)
    public List<GrievanceResponse> list() { return grievances.findAll().stream().map(GrievanceResponse::from).toList(); }
    @Transactional(readOnly = true)
    public Page<GrievanceResponse> search(String query, String category, String severity, String status, Pageable pageable) {
        String normalizedQuery = query == null || query.isBlank() ? null : query.trim();
        return grievances.search(normalizedQuery, blankToNull(category), blankToNull(severity), blankToNull(status), pageable)
            .map(GrievanceResponse::from);
    }
    @Transactional(readOnly = true)
    public GrievanceResponse get(String id) { return GrievanceResponse.from(find(id)); }
    @Transactional
    public GrievanceResponse update(String id, GrievanceRequest request) {
        Grievance grievance = grievances.findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Grievance not found: " + id));
        String oldStatus = grievance.getStatus();
        String oldDepartment = grievance.getDepartment() == null ? "" : grievance.getDepartment().getName();
        validateTransition(oldStatus, request.status());
        validateResolution(request.status(), request.resolutionDetails());
        grievance.setCitizen(citizen(request.citizenId()));
        apply(grievance, request, false);
        LocalDateTime now = LocalDateTime.now();
        grievance.setUpdatedAt(now);
        if (!oldDepartment.equals(request.assignedDepartment() == null ? "" : request.assignedDepartment())) {
            grievance.setAssignedAt(now);
            addHistory(grievance, "Department assigned", "Assigned to " + (request.assignedDepartment() == null ? "unassigned" : request.assignedDepartment()),
                grievance.getStatus(), oldStatus, grievance.getStatus(), "OFFICER", now);
        }
        if (!oldStatus.equals(grievance.getStatus())) {
            if ("Resolved".equals(grievance.getStatus())) grievance.setResolvedAt(now);
            if ("Closed".equals(grievance.getStatus())) grievance.setClosedAt(now);
            addHistory(grievance, "Status updated", "Status changed from " + oldStatus + " to " + grievance.getStatus() + ".",
                grievance.getStatus(), oldStatus, grievance.getStatus(), "OFFICER", now);
        }
        Grievance saved = grievances.save(grievance);
        if (!"Resolved".equals(oldStatus) && "Resolved".equals(saved.getStatus())) {
            enqueueResolvedEvent(saved);
        }
        return GrievanceResponse.from(saved);
    }
    @Transactional
    public void delete(String id) {
        find(id);
        history.deleteForGrievance(id);
        escalations.deleteForGrievance(id);
        grievances.deleteById(id);
    }
    @Transactional(readOnly = true)
    public List<HistoryResponse> history(String id) {
        find(id);
        return history.findByGrievance_IdOrderByCreatedAtAsc(id).stream().map(HistoryResponse::from).toList();
    }
    @Transactional
    public GrievanceResponse escalate(String id, EscalateRequest request) {
        Grievance grievance = find(id);
        String previousStatus = grievance.getStatus();
        if (List.of("Resolved", "Closed").contains(grievance.getStatus())) throw new IllegalStateException("Resolved or closed grievances cannot be escalated.");
        if (grievance.getEscalationLevel() >= 3) throw new IllegalStateException("This grievance is already at the highest escalation level.");
        int nextLevel = grievance.getEscalationLevel() + 1;
        String officer = switch (nextLevel) {
            case 2 -> "Department Head";
            case 3 -> "Municipal Commissioner";
            default -> "Department Officer";
        };
        LocalDateTime now = LocalDateTime.now();
        grievance.setEscalationLevel(nextLevel); grievance.setStatus("Escalated"); grievance.setUpdatedAt(now);
        grievances.save(grievance);
        escalations.save(new Escalation(grievance, nextLevel, request.reason(), officer, now));
        addHistory(grievance, "Escalated to Level " + nextLevel, request.reason(), "Escalated",
            previousStatus, "Escalated", "OFFICER", now);
        enqueueEscalatedEvent(grievance, now);
        return GrievanceResponse.from(grievance);
    }
    @Transactional(readOnly = true)
    public List<EscalationResponse> listEscalations() { return escalations.findAll().stream().map(EscalationResponse::from).toList(); }
    @Transactional(readOnly = true)
    public List<GrievanceResponse> overdue() {
        LocalDate today = LocalDate.now();
        return grievances.findByStatusNotIn(List.of("Resolved", "Closed")).stream()
            .filter(g -> g.getSlaDeadline() != null && g.getSlaDeadline().isBefore(today))
            .map(GrievanceResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public List<java.util.Map<String, Object>> performance() {
        return grievances.findAll().stream().collect(java.util.stream.Collectors.groupingBy(
            g -> g.getDepartment() == null ? "Unassigned" : g.getDepartment().getName(),
            java.util.LinkedHashMap::new,
            java.util.stream.Collectors.toList())).entrySet().stream().map(entry -> {
                List<Grievance> records = entry.getValue();
                long resolved = records.stream().filter(g -> List.of("Resolved", "Closed").contains(g.getStatus())).count();
                long overdueCount = records.stream().filter(g -> !List.of("Resolved", "Closed").contains(g.getStatus())
                    && g.getSlaDeadline() != null && g.getSlaDeadline().isBefore(LocalDate.now())).count();
                return java.util.Map.<String, Object>of("department", entry.getKey(), "total", records.size(), "resolved", resolved,
                    "pending", records.size() - resolved, "overdue", overdueCount);
            }).toList();
    }
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> summary() {
        List<Grievance> all = grievances.findAll();
        List<Grievance> resolved = all.stream().filter(g -> List.of("Resolved", "Closed").contains(g.getStatus())).toList();
        long overdue = all.stream().filter(g -> !List.of("Resolved", "Closed").contains(g.getStatus())
            && g.getSlaDeadline() != null && g.getSlaDeadline().isBefore(LocalDate.now())).count();
        long onTime = resolved.stream().filter(g -> g.getSlaDeadline() == null || g.getResolvedAt() == null
            || !g.getResolvedAt().toLocalDate().isAfter(g.getSlaDeadline())).count();
        double average = resolved.stream().filter(g -> g.getResolvedAt() != null && g.getCreatedAt() != null)
            .mapToLong(g -> java.time.Duration.between(g.getCreatedAt(), g.getResolvedAt()).toHours()).average().orElse(0) / 24.0;
        return java.util.Map.of("totalGrievances", all.size(), "resolvedGrievances", resolved.size(),
            "pendingGrievances", all.size() - resolved.size(), "overdueGrievances", overdue,
            "averageResolutionDays", Math.round(average * 10.0) / 10.0,
            "slaCompliancePercentage", resolved.isEmpty() ? 0 : Math.round(onTime * 100.0 / resolved.size()));
    }
    private void apply(Grievance g, GrievanceRequest r, boolean create) {
        g.setCategory(r.category()); g.setDescription(r.description()); g.setLocation(r.location());
        g.setSeverity(r.severity()); g.setStatus(r.status()); g.setSlaDeadline(calculateSlaDeadline(r.category(), r.severity(), r.slaDeadline()));
        g.setEscalationLevel(r.escalationLevel()); g.setResolutionDetails(r.resolutionDetails()); g.setEta(r.eta());
        String departmentName = r.assignedDepartment() == null || r.assignedDepartment().isBlank()
            ? routeDepartment(r.category())
            : r.assignedDepartment().trim();
        g.setDepartment(departmentName == null ? null : departments.findByName(departmentName)
            .orElseThrow(() -> new IllegalArgumentException("Unknown department: " + departmentName)));
    }
    private Citizen citizen(String id) { return citizens.findById(id).orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + id)); }
    private Grievance find(String id) { return grievances.findById(id).orElseThrow(() -> new EntityNotFoundException("Grievance not found: " + id)); }
    private void addHistory(Grievance g, String title, String detail, String status,
                            String previousStatus, String newStatus, String actor, LocalDateTime time) {
        history.save(new GrievanceHistory(g, title, detail, status, previousStatus, newStatus, actor, time));
    }
    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
    private LocalDate calculateSlaDeadline(String category, String severity, LocalDate requestedDeadline) {
        int days = switch (severity) {
            case "Critical" -> 1;
            case "High" -> 3;
            case "Medium" -> 7;
            default -> 14;
        };
        if (Map.of("Water Supply", 1, "Public Safety", 1).containsKey(category) && "Critical".equals(severity)) days = 1;
        return LocalDate.now().plusDays(days);
    }
    private String routeDepartment(String category) {
        return switch (category) {
            case "Water Supply" -> "Water Dept";
            case "Electricity" -> "Electricity Dept";
            case "Roads" -> "Roads & Infrastructure";
            case "Sanitation" -> "Sanitation Dept";
            case "Drainage" -> "Drainage Dept";
            case "Public Safety" -> "Public Safety Dept";
            default -> null;
        };
    }
    private void validateTransition(String previousStatus, String newStatus) {
        if (previousStatus == null) {
            if (!Set.of("Submitted", "In Progress", "Escalated", "Resolved", "Closed").contains(newStatus))
                throw new IllegalArgumentException("Invalid grievance status: " + newStatus);
            return;
        }
        Map<String, Set<String>> allowed = Map.of(
            "Submitted", Set.of("In Progress", "Escalated", "Closed"),
            "In Progress", Set.of("Escalated", "Resolved", "Closed"),
            "Escalated", Set.of("In Progress", "Resolved", "Closed"),
            "Resolved", Set.of("Closed"),
            "Closed", Set.of()
        );
        if (!allowed.getOrDefault(previousStatus, Set.of()).contains(newStatus))
            throw new IllegalStateException("Invalid grievance status transition: " + previousStatus + " -> " + newStatus);
    }
    private void validateResolution(String status, String resolutionDetails) {
        if (Set.of("Resolved", "Closed").contains(status)
            && (resolutionDetails == null || resolutionDetails.isBlank()))
            throw new IllegalArgumentException("Resolution details are required when resolving or closing a grievance.");
    }

    private void enqueueResolvedEvent(Grievance grievance) {
        if (grievance.getCreatedAt() == null || grievance.getResolvedAt() == null
            || grievance.getSlaDeadline() == null) {
            throw new IllegalStateException("A resolved grievance must have creation, resolution, and SLA timestamps.");
        }
        boolean withinSla = !grievance.getResolvedAt().toLocalDate().isAfter(grievance.getSlaDeadline());
        String department = grievance.getDepartment() == null
            ? grievance.getCategory() : grievance.getDepartment().getName();
        long hours = Duration.between(grievance.getCreatedAt(), grievance.getResolvedAt()).toHours();
        String payload = grievance.getId() + ":" + department + ":" + withinSla + ":" + hours;
        domainEvents.enqueueOnce("grievance-resolved:" + grievance.getId(),
            "grievance-resolved", grievance.getId(), payload);
    }

    private void enqueueFiledEvent(Grievance grievance, LocalDateTime createdAt) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("grievanceId", grievance.getId());
        payload.put("department", grievance.getDepartment() == null
            ? "Unassigned" : grievance.getDepartment().getName());
        payload.put("category", grievance.getCategory());
        payload.put("severity", grievance.getSeverity());
        payload.put("createdAt", createdAt);
        domainEvents.enqueueOnce("grievance-filed:" + grievance.getId(),
            "grievance-filed", grievance.getId(), payload);
    }

    private void enqueueEscalatedEvent(Grievance grievance, LocalDateTime escalatedAt) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("grievanceId", grievance.getId());
        payload.put("department", grievance.getDepartment() == null
            ? "Unassigned" : grievance.getDepartment().getName());
        payload.put("escalationLevel", grievance.getEscalationLevel());
        payload.put("escalatedAt", escalatedAt);
        domainEvents.enqueueOnce("grievance-escalated:" + grievance.getId() + ":" + grievance.getEscalationLevel(),
            "grievance-escalated", grievance.getId() + ":" + grievance.getEscalationLevel(), payload);
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void escalateOverdueGrievances() {
        LocalDate today = LocalDate.now();
        for (Grievance grievance : grievances.findByStatusNotIn(List.of("Resolved", "Closed"))) {
            if (grievance.getSlaDeadline() != null && grievance.getSlaDeadline().isBefore(today)
                && grievance.getEscalationLevel() < 3) {
                String previousStatus = grievance.getStatus();
                int nextLevel = grievance.getEscalationLevel() + 1;
                LocalDateTime now = LocalDateTime.now();
                grievance.setEscalationLevel(nextLevel);
                grievance.setStatus("Escalated");
                grievance.setUpdatedAt(now);
                grievances.save(grievance);
                String officer = nextLevel == 3 ? "Municipal Commissioner" : "Department Head";
                escalations.save(new Escalation(grievance, nextLevel, "Automatically escalated because SLA is overdue.", officer, now));
                addHistory(grievance, "Automatically escalated to Level " + nextLevel,
                    "Escalated because the SLA deadline passed.", "Escalated",
                    previousStatus, "Escalated", "SYSTEM_SCHEDULER", now);
                enqueueEscalatedEvent(grievance, now);
            }
        }
    }
}
