package com.civicpulse.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CitizenRequest(
    @NotBlank @Size(max = 120) String fullName,
    @Past LocalDate dateOfBirth,
    @Size(max = 30) String gender,
    @NotBlank @Pattern(regexp = "[0-9+() .-]{8,20}") String phoneNumber,
    @NotBlank @Email @Size(max = 160) String email,
    @NotBlank @Size(max = 400) String address,
    @NotNull @Min(1) @Max(999) Integer wardNumber
) {}
