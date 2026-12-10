package com.civicpulse.dto;

import com.civicpulse.entity.WorkflowHistory;
import java.time.LocalDateTime;

public record WorkflowResponse(Long id, String stage, String action, String remarks, String actedBy, LocalDateTime createdAt) {
    public static WorkflowResponse from(WorkflowHistory h) {
        return new WorkflowResponse(h.getId(), h.getStage(), h.getAction(), h.getRemarks(), h.getActedBy(), h.getCreatedAt());
    }
}
