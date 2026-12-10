package com.civicpulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ServiceApplicationRequest(
    @NotBlank String citizenId,
    @NotBlank @Size(max = 120) String serviceName,
    @Pattern(regexp = "Submitted|Under Review|Approved|Completed|Rejected") String status,
    @Size(max = 2000) String notes
) {}
