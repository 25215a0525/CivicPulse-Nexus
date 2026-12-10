package com.civicpulse.dto;

import com.civicpulse.entity.ServiceApplication;
import java.time.LocalDateTime;

public record ServiceApplicationResponse(String id, String citizenId, String citizenName, String serviceName,
                                         String status, String notes, LocalDateTime createdAt, LocalDateTime updatedAt) {
    public static ServiceApplicationResponse from(ServiceApplication a) {
        return new ServiceApplicationResponse(a.getId(), a.getCitizen().getId(), a.getCitizen().getFullName(),
            a.getService().getName(), a.getStatus(), a.getNotes(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
