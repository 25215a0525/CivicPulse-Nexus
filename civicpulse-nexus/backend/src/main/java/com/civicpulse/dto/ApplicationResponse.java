package com.civicpulse.dto;

import com.civicpulse.entity.MunicipalApplication;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ApplicationResponse(
    String id, String citizenId, String applicantName, String serviceType, String department, String status,
    String workflowStage, String description, String mobile, String email, String address, Integer ward,
    LocalDate applicationDate, String childName, LocalDate childDateOfBirth, String businessName, String permitType,
    String remarks, boolean sample, LocalDateTime createdAt, LocalDateTime updatedAt
) {
    public static ApplicationResponse from(MunicipalApplication a) {
        return new ApplicationResponse(a.getId(), a.getCitizen().getId(), a.getApplicantName(),
            a.getService().getName(), a.getDepartment() == null ? "" : a.getDepartment().getName(),
            a.getStatus(), a.getWorkflowStage(), a.getDescription(), a.getMobile(), a.getEmail(), a.getAddress(),
            a.getWard(), a.getApplicationDate(), a.getChildName(), a.getChildDateOfBirth(), a.getBusinessName(),
            a.getPermitType(), a.getRemarks(), a.isSample(), a.getCreatedAt(), a.getUpdatedAt());
    }
}
