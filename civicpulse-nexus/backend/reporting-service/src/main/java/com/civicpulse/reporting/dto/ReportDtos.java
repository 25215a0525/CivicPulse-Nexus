package com.civicpulse.reporting.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public final class ReportDtos {
    private ReportDtos() {}

    public record SummaryResponse(
        BigDecimal citizenSatisfaction,
        BigDecimal serviceSla,
        BigDecimal revenueCollected,
        BigDecimal welfareDisbursed,
        BigDecimal resolutionRate,
        BigDecimal mttrHours
    ) {}

    public record DepartmentResponse(
        String department,
        long filed,
        long resolved,
        BigDecimal serviceSla,
        BigDecimal mttrHours
    ) {}

    public record TrendResponse(LocalDate date, long filed, long resolved) {}

    public record FeedbackRequest(
        @Size(max = 120) String citizenId,
        @NotNull @Min(1) @Max(5) Integer rating,
        @Size(max = 2000) String remarks
    ) {}

    public record FeedbackResponse(String id, String citizenId, int rating, String remarks, LocalDateTime createdAt) {}
}
