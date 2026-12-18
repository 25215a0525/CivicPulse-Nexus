package com.civicpulse.welfare.dto;

import com.civicpulse.welfare.WelfareTypes.BeneficiaryStatus;
import com.civicpulse.welfare.WelfareTypes.DisbursementStatus;
import com.civicpulse.welfare.WelfareTypes.SchemeStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class WelfareDtos {
    private WelfareDtos() {}

    public record SchemeRequest(
        @NotBlank @Size(max = 40) String code,
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 120) String department,
        @Size(max = 2000) String description,
        @NotNull @Positive BigDecimal allocatedBudget,
        @NotNull @Positive BigDecimal benefitAmount,
        @NotNull @Min(0) Integer minAge,
        @NotNull @Min(0) Integer maxAge,
        @NotNull @PositiveOrZero BigDecimal maxAnnualIncome,
        @NotEmpty List<@NotNull @Positive Integer> allowedWards,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate
    ) {}

    public record EligibilityRequest(
        @NotBlank String citizenId,
        @NotNull @PositiveOrZero BigDecimal declaredIncome
    ) {}

    public record EnrollmentRequest(
        @NotBlank String citizenId,
        @NotNull @PositiveOrZero BigDecimal declaredIncome
    ) {}

    public record BeneficiaryStatusRequest(@NotNull BeneficiaryStatus status) {}

    public record DisbursementRequest(
        @NotNull @Positive Long beneficiaryId,
        @NotBlank @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "paymentPeriod must be YYYY-MM")
        String paymentPeriod
    ) {}

    public record PaymentFailureRequest(@NotBlank @Size(max = 1000) String reason) {}

    public record BudgetRequest(
        @NotBlank @Size(max = 120) String department,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}", message = "fiscalYear must be YYYY-YY")
        String fiscalYear,
        @NotNull @Positive BigDecimal allocatedAmount
    ) {}

    public record ManualExpenseRequest(
        @NotBlank @Size(max = 80) String category,
        @NotNull @Positive BigDecimal amount,
        @NotBlank @Size(max = 1000) String description
    ) {}

    public record SchemeResponse(
        Long id, String code, String name, String department, String description,
        BigDecimal allocatedBudget, BigDecimal benefitAmount, Integer minAge,
        Integer maxAge, BigDecimal maxAnnualIncome, List<Integer> allowedWards,
        SchemeStatus status, LocalDate startDate, LocalDate endDate, LocalDateTime createdAt
    ) {}

    public record EligibilityResponse(
        boolean eligible, List<String> failedReasons, Integer age, Long schemeId, String citizenId
    ) {}

    public record BeneficiaryResponse(
        Long id, Long schemeId, String citizenId, String citizenName, BigDecimal declaredIncome,
        BeneficiaryStatus status, String rejectionReason, LocalDateTime enrolledAt
    ) {}

    public record BeneficiaryHistoryResponse(
        Long id, BeneficiaryStatus previousStatus, BeneficiaryStatus newStatus,
        String actor, String details, LocalDateTime createdAt
    ) {}

    public record SchemeSummaryResponse(
        SchemeResponse scheme, long beneficiaryCount, long activeBeneficiaryCount,
        BigDecimal paidAmount, BigDecimal pendingAmount, BigDecimal remainingAllocation
    ) {}

    public record ComplianceResponse(
        boolean compliant, List<String> violations, Long beneficiaryId, Long schemeId,
        String paymentPeriod, BigDecimal amount, BigDecimal remainingAllocation
    ) {}

    public record DisbursementResponse(
        Long id, Long beneficiaryId, Long schemeId, String schemeCode, String department,
        String citizenId, BigDecimal amount, String paymentPeriod, DisbursementStatus status,
        String reference, String createdBy, String approvedBy, LocalDateTime createdAt,
        LocalDateTime paidAt, String failureReason
    ) {}

    public record BudgetResponse(
        Long id, String department, String fiscalYear, BigDecimal allocatedAmount,
        BigDecimal spentAmount, BigDecimal remainingAmount, Long version, LocalDateTime createdAt
    ) {}

    public record ExpenseResponse(
        Long id, Long budgetId, String category, BigDecimal amount, String description,
        String sourceType, String sourceRef, LocalDateTime createdAt
    ) {}

    public record ExpenseCategoryResponse(String category, BigDecimal amount) {}

    public record DepartmentUtilization(
        String department, BigDecimal allocatedAmount, BigDecimal spentAmount,
        BigDecimal remainingAmount, BigDecimal utilizationPercentage, String status
    ) {}

    public record UtilizationReport(
        String fiscalYear, List<DepartmentUtilization> departments,
        BigDecimal overallAllocatedAmount, BigDecimal overallSpentAmount,
        BigDecimal overallRemainingAmount, BigDecimal overallUtilizationPercentage,
        String overallStatus
    ) {}
}
