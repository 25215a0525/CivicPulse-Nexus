package com.civicpulse.dto;

import com.civicpulse.entity.License;
import java.time.LocalDate;

public record LicenseResponse(Long id, String licenseNumber, String businessName, String owner, String licenseType,
                              LocalDate issueDate, LocalDate expiryDate, String status) {
    public static LicenseResponse from(License l) {
        return new LicenseResponse(l.getId(), l.getLicenseNumber(), l.getBusiness().getName(),
            l.getBusiness().getOwner().getFullName(), l.getLicenseType(), l.getIssueDate(), l.getExpiryDate(), l.getStatus());
    }
}
