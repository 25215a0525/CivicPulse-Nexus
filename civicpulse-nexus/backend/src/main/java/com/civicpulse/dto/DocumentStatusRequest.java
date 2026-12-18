package com.civicpulse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DocumentStatusRequest(@NotBlank @Size(min = 8, max = 2000) String reason) {}
