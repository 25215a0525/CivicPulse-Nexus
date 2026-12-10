package com.civicpulse.dto;

import com.civicpulse.entity.Approval;
import java.time.LocalDateTime;

public record ApprovalResponse(Long id, String applicationId, String decision, String remarks, String administrator, LocalDateTime createdAt) {
    public static ApprovalResponse from(Approval approval) {
        return new ApprovalResponse(approval.getId(), approval.getApplication().getId(), approval.getDecision(),
            approval.getRemarks(), approval.getAdministrator(), approval.getCreatedAt());
    }
}
