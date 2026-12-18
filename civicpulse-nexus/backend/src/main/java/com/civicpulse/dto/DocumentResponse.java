package com.civicpulse.dto;

import com.civicpulse.entity.ApplicationDocument;
import java.time.LocalDateTime;

public record DocumentResponse(Long id, String applicationId, String documentType, String fileName, String contentType,
                               Long fileSize, String status, String rejectionReason, LocalDateTime uploadedAt,
                               LocalDateTime verifiedAt, String sha256Hash) {
    public static DocumentResponse from(ApplicationDocument d) {
        return new DocumentResponse(d.getId(), d.getApplication().getId(), d.getDocumentType(), d.getFileName(),
            d.getContentType(), d.getFileSize(), d.getStatus(), d.getRejectionReason(), d.getUploadedAt(), d.getVerifiedAt(),
            d.getSha256Hash());
    }
}
