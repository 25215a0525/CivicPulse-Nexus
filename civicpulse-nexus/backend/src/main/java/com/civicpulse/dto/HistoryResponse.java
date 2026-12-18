package com.civicpulse.dto;

import com.civicpulse.entity.GrievanceHistory;
import java.time.LocalDateTime;

public record HistoryResponse(Long id, String title, String description, String status,
                              String previousStatus, String newStatus, String actor, LocalDateTime createdAt) {
    public static HistoryResponse from(GrievanceHistory history) {
        return new HistoryResponse(history.getId(), history.getTitle(), history.getDescription(), history.getStatus(),
            history.getPreviousStatus(), history.getNewStatus(), history.getActor(), history.getCreatedAt());
    }
}
