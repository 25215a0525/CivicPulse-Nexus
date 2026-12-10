package com.civicpulse.service;

import com.civicpulse.dto.*;
import com.civicpulse.entity.*;
import com.civicpulse.repository.*;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GrievanceServiceManager {
    private final GrievanceRepository grievances;
    private final CitizenRepository citizens;
    private final DepartmentRepository departments;
    private final GrievanceHistoryRepository history;
    private final EscalationRepository escalations;

    public GrievanceServiceManager(GrievanceRepository grievances, CitizenRepository citizens, DepartmentRepository departments,
                                   GrievanceHistoryRepository history, EscalationRepository escalations) {
        this.grievances = grievances; this.citizens = citizens; this.departments = departments;
        this.history = history; this.escalations = escalations;
    }
    @Transactional
    public GrievanceResponse create(GrievanceRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Grievance grievance = new Grievance();
        grievance.setId(IdGenerator.create("GRV"));
        grievance.setCitizen(citizen(request.citizenId()));
        apply(grievance, request, true);
        grievance.setCreatedAt(now); grievance.setUpdatedAt(now);
        if (grievance.getDepartment() != null) grievance.setAssignedAt(now);
        if ("Resolved".equals(grievance.getStatus())) grievance.setResolvedAt(now);
        if ("Closed".equals(grievance.getStatus())) grievance.setClosedAt(now);
        grievance = grievances.save(grievance);
        addHistory(grievance, "Grievance submitted", "Citizen grievance registered.", grievance.getStatus(), now);
        return GrievanceResponse.from(grievance);
    }
    @Transactional(readOnly = true)
    public List<GrievanceResponse> list() { return grievances.findAll().stream().map(GrievanceResponse::from).toList(); }
    @Transactional(readOnly = true)
    public GrievanceResponse get(String id) { return GrievanceResponse.from(find(id)); }
    @Transactional
    public GrievanceResponse update(String id, GrievanceRequest request) {
        Grievance grievance = find(id);
        String oldStatus = grievance.getStatus();
        String oldDepartment = grievance.getDepartment() == null ? "" : grievance.getDepartment().getName();
        grievance.setCitizen(citizen(request.citizenId()));
        apply(grievance, request, false);
        LocalDateTime now = LocalDateTime.now();
        grievance.setUpdatedAt(now);
        if (!oldDepartment.equals(request.assignedDepartment() == null ? "" : request.assignedDepartment())) {
            grievance.setAssignedAt(now);
            addHistory(grievance, "Department assigned", "Assigned to " + (request.assignedDepartment() == null ? "unassigned" : request.assignedDepartment()), grievance.getStatus(), now);
        }
        if (!oldStatus.equals(grievance.getStatus())) {
            if ("Resolved".equals(grievance.getStatus())) grievance.setResolvedAt(now);
            if ("Closed".equals(grievance.getStatus())) grievance.setClosedAt(now);
            addHistory(grievance, "Status updated", "Status changed from " + oldStatus + " to " + grievance.getStatus() + ".", grievance.getStatus(), now);
        }
        return GrievanceResponse.from(grievances.save(grievance));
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
        addHistory(grievance, "Escalated to Level " + nextLevel, request.reason(), "Escalated", now);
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
        g.setSeverity(r.severity()); g.setStatus(r.status()); g.setSlaDeadline(r.slaDeadline());
        g.setEscalationLevel(r.escalationLevel()); g.setResolutionDetails(r.resolutionDetails()); g.setEta(r.eta());
        String departmentName = r.assignedDepartment() == null || r.assignedDepartment().isBlank() ? null : r.assignedDepartment().trim();
        g.setDepartment(departmentName == null ? null : departments.findByName(departmentName)
            .orElseThrow(() -> new IllegalArgumentException("Unknown department: " + departmentName)));
    }
    private Citizen citizen(String id) { return citizens.findById(id).orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + id)); }
    private Grievance find(String id) { return grievances.findById(id).orElseThrow(() -> new EntityNotFoundException("Grievance not found: " + id)); }
    private void addHistory(Grievance g, String title, String detail, String status, LocalDateTime time) {
        history.save(new GrievanceHistory(g, title, detail, status, time));
    }
}
