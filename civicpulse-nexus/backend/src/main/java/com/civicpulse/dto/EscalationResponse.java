package com.civicpulse.dto;

import com.civicpulse.entity.Escalation;
import java.time.LocalDateTime;

public record EscalationResponse(Long id, String grievanceId, Integer level, String reason, String responsibleOfficer, LocalDateTime escalatedAt) {
    public static EscalationResponse from(Escalation e) {
        return new EscalationResponse(e.getId(), e.getGrievanceId(), e.getLevel(), e.getReason(), e.getResponsibleOfficer(), e.getEscalatedAt());
    }
}
