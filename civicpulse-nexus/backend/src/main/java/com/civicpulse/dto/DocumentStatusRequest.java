package com.civicpulse.dto;

import jakarta.validation.constraints.Size;

public record DocumentStatusRequest(@Size(max = 2000) String reason) {}
