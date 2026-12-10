package com.civicpulse.dto;

import com.civicpulse.entity.Permit;
import java.time.LocalDate;

public record PermitResponse(Long id, String permitNumber, String applicationId, String permitType, String applicantName,
                             String businessName, String status, LocalDate issueDate, LocalDate expiryDate, String issuedBy) {
    public static PermitResponse from(Permit p) {
        var a = p.getApplication();
        return new PermitResponse(p.getId(), p.getPermitNumber(), a == null ? null : a.getId(), p.getPermitType(),
            a == null ? null : a.getApplicantName(), p.getBusinessName(), p.getStatus(), p.getIssueDate(), p.getExpiryDate(), p.getIssuedBy());
    }
}
