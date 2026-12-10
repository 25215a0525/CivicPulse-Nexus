package com.civicpulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record LicenseRequest(
    @NotBlank @Size(max = 160) String businessName,
    @NotBlank @Size(max = 32) String ownerCitizenId,
    @NotBlank @Size(max = 100) String licenseType,
    LocalDate issueDate,
    LocalDate expiryDate,
    @Size(max = 30) String status
) {}
