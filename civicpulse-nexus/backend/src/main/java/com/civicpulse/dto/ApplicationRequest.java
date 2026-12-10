package com.civicpulse.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record ApplicationRequest(
    @NotBlank String citizenId,
    @NotBlank @Size(max = 120) String serviceName,
    @NotBlank @Size(max = 200) String applicantName,
    @Pattern(regexp = "[0-9+() .-]{8,20}") String mobile,
    @Email String email,
    @NotBlank @Size(max = 400) String address,
    @NotNull @Min(1) @Max(999) Integer ward,
    @NotBlank @Size(max = 2000) String description,
    LocalDate applicationDate,
    @Size(max = 200) String childName,
    @PastOrPresent LocalDate childDateOfBirth,
    @Size(max = 100) String businessName,
    @Size(max = 100) String permitType,
    @Size(max = 100) String department,
    @Size(max = 30) String status
) {}
