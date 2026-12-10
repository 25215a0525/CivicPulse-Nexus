package com.civicpulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EscalateRequest(@NotBlank @Size(min = 8, max = 1000) String reason) {}
