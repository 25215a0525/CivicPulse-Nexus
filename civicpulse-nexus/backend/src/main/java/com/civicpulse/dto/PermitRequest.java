package com.civicpulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record PermitRequest(
    @NotBlank String applicationId,
    @NotBlank @Size(max = 100) String permitType,
    @Size(max = 100) String businessName,
    @Size(max = 30) String status,
    LocalDate issueDate,
    LocalDate expiryDate
) {}
