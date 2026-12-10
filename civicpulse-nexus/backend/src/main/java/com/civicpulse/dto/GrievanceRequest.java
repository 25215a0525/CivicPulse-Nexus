package com.civicpulse.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record GrievanceRequest(
    @NotBlank String citizenId,
    @NotBlank @Pattern(regexp = "Water Supply|Electricity|Roads|Sanitation|Drainage|Public Safety") String category,
    @NotBlank @Size(max = 2000) String description,
    @NotBlank @Size(max = 240) String location,
    @NotBlank @Pattern(regexp = "Low|Medium|High|Critical") String severity,
    @NotBlank @Pattern(regexp = "Submitted|In Progress|Escalated|Resolved|Closed") String status,
    @Size(max = 100) String assignedDepartment,
    @NotNull LocalDate slaDeadline,
    @NotNull @Min(1) @Max(3) Integer escalationLevel,
    @Size(max = 2000) String resolutionDetails,
    @Size(max = 40) String eta
) {}
