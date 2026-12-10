package com.civicpulse.dto;

import com.civicpulse.entity.Grievance;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record GrievanceResponse(
    String id, String citizenId, String citizenName, Integer ward, String category, String description, String location,
    String severity, String status, String assignedDepartment, LocalDate slaDeadline, Integer escalationLevel,
    String resolutionDetails, String eta, LocalDateTime createdAt, LocalDateTime updatedAt, LocalDateTime assignedAt,
    LocalDateTime resolvedAt, LocalDateTime closedAt, boolean sample
) {
    public static GrievanceResponse from(Grievance g) {
        return new GrievanceResponse(g.getId(), g.getCitizen().getId(), g.getCitizen().getFullName(),
            g.getCitizen().getWardNumber(), g.getCategory(), g.getDescription(), g.getLocation(), g.getSeverity(),
            g.getStatus(), g.getDepartment() == null ? "" : g.getDepartment().getName(), g.getSlaDeadline(),
            g.getEscalationLevel(), g.getResolutionDetails(), g.getEta(), g.getCreatedAt(), g.getUpdatedAt(),
            g.getAssignedAt(), g.getResolvedAt(), g.getClosedAt(), g.isSample());
    }
}
