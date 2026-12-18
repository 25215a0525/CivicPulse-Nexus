package com.civicpulse.welfare.service;

import com.civicpulse.welfare.WelfareTypes.ExpenseSourceType;
import com.civicpulse.welfare.dto.WelfareDtos.BudgetRequest;
import com.civicpulse.welfare.dto.WelfareDtos.BudgetResponse;
import com.civicpulse.welfare.dto.WelfareDtos.DepartmentUtilization;
import com.civicpulse.welfare.dto.WelfareDtos.ExpenseCategoryResponse;
import com.civicpulse.welfare.dto.WelfareDtos.ExpenseResponse;
import com.civicpulse.welfare.dto.WelfareDtos.ManualExpenseRequest;
import com.civicpulse.welfare.dto.WelfareDtos.UtilizationReport;
import com.civicpulse.welfare.entity.DepartmentBudget;
import com.civicpulse.welfare.entity.Expense;
import com.civicpulse.welfare.events.DisbursementPaidEvent;
import com.civicpulse.welfare.repository.DepartmentBudgetRepository;
import com.civicpulse.welfare.repository.ExpenseRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BudgetService {
    private static final Logger log = LoggerFactory.getLogger(BudgetService.class);
    private static final BigDecimal NINETY_FIVE = new BigDecimal("95");
    private final DepartmentBudgetRepository budgets;
    private final ExpenseRepository expenses;
    private final WelfareAuditService audit;

    public BudgetService(DepartmentBudgetRepository budgets, ExpenseRepository expenses, WelfareAuditService audit) {
        this.budgets = budgets;
        this.expenses = expenses;
        this.audit = audit;
    }

    @Transactional
    public BudgetResponse createBudget(BudgetRequest request) {
        String department = request.department().trim();
        if (!FiscalYear.isValid(request.fiscalYear())) {
            throw new IllegalArgumentException("fiscalYear must be a valid April-to-March year such as 2026-27.");
        }
        if (budgets.existsByDepartmentIgnoreCaseAndFiscalYear(department, request.fiscalYear())) {
            throw new IllegalStateException("A budget already exists for this department and fiscal year.");
        }
        DepartmentBudget budget = budgets.save(new DepartmentBudget(
            department, request.fiscalYear(), request.allocatedAmount()));
        audit.record("CREATED", "DepartmentBudget", budget.getId(),
            "Created " + request.fiscalYear() + " budget for " + department);
        return toResponse(budget);
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> listBudgets(String fiscalYear) {
        String year = fiscalYear == null || fiscalYear.isBlank()
            ? FiscalYear.forDate(LocalDate.now()) : fiscalYear;
        if (!FiscalYear.isValid(year)) throw new IllegalArgumentException("fiscalYear must use YYYY-YY and be an April-to-March year.");
        return budgets.findByFiscalYearOrderByDepartmentAsc(year).stream().map(this::toResponse).toList();
    }

    @Transactional
    public ExpenseResponse addManualExpense(Long budgetId, ManualExpenseRequest request) {
        DepartmentBudget budget = budgets.findByIdForUpdate(budgetId)
            .orElseThrow(() -> new EntityNotFoundException("Department budget not found: " + budgetId));
        if (budget.getRemainingAmount().compareTo(request.amount()) < 0) {
            throw new IllegalStateException("Expense exceeds the budget's remaining amount.");
        }
        String sourceRef = "MANUAL-" + UUID.randomUUID().toString().toUpperCase(Locale.ROOT);
        Expense expense = expenses.save(new Expense(budget, request.category().trim(), request.amount(),
            request.description().trim(), ExpenseSourceType.MANUAL, sourceRef));
        budget.addSpentAmount(expense.getAmount());
        audit.record("RECORDED", "Expense", expense.getId(),
            "Manual " + expense.getCategory() + " expense " + expense.getAmount() + " " + sourceRef);
        checkUtilizationAlert(budget);
        return toResponse(expense);
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> listExpenses(Long budgetId) {
        if (!budgets.existsById(budgetId)) throw new EntityNotFoundException("Department budget not found: " + budgetId);
        return expenses.findByBudget_IdOrderByCreatedAtDesc(budgetId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ExpenseCategoryResponse> categoryTotals(Long budgetId) {
        if (!budgets.existsById(budgetId)) throw new EntityNotFoundException("Department budget not found: " + budgetId);
        return expenses.sumByCategory(budgetId).stream()
            .map(row -> new ExpenseCategoryResponse((String) row[0], (BigDecimal) row[1])).toList();
    }

    @Transactional(readOnly = true)
    public UtilizationReport report(String fiscalYear) {
        String year = fiscalYear == null || fiscalYear.isBlank()
            ? FiscalYear.forDate(LocalDate.now()) : fiscalYear;
        if (!FiscalYear.isValid(year)) throw new IllegalArgumentException("fiscalYear must use YYYY-YY and be an April-to-March year.");
        List<DepartmentBudget> records = budgets.findByFiscalYearOrderByDepartmentAsc(year);
        List<DepartmentUtilization> rows = records.stream().map(this::toUtilization).toList();
        BigDecimal allocated = records.stream().map(DepartmentBudget::getAllocatedAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal spent = records.stream().map(DepartmentBudget::getSpentAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remaining = allocated.subtract(spent);
        BigDecimal percentage = utilization(spent, allocated);
        return new UtilizationReport(year, rows, allocated, spent, remaining, percentage, status(percentage));
    }

    @Transactional
    public void recordDisbursementExpense(DisbursementPaidEvent event) {
        if (expenses.findBySourceRef(event.reference()).isPresent()) return;
        if (!FiscalYear.isValid(event.fiscalYear())) {
            throw new IllegalArgumentException("Disbursement event contains an invalid fiscal year.");
        }
        DepartmentBudget budget = budgets.findByDepartmentAndFiscalYearForUpdate(
                event.department(), event.fiscalYear())
            .orElseThrow(() -> new EntityNotFoundException("No department budget exists for "
                + event.department() + " in " + event.fiscalYear()));
        if (expenses.findBySourceRef(event.reference()).isPresent()) return;
        Expense expense = expenses.save(new Expense(budget, "WELFARE_PAYOUT", event.amount(),
            "Welfare disbursement " + event.disbursementId() + " to citizen " + event.citizenId(),
            ExpenseSourceType.DISBURSEMENT, event.reference()));
        budget.addSpentAmount(expense.getAmount());
        audit.record("RECORDED", "Expense", expense.getId(),
            "Disbursement expense recorded from event " + event.reference());
        checkUtilizationAlert(budget);
    }

    private void checkUtilizationAlert(DepartmentBudget budget) {
        BigDecimal percentage = utilization(budget.getSpentAmount(), budget.getAllocatedAmount());
        if (percentage.compareTo(NINETY_FIVE) >= 0) {
            log.warn("Budget utilization alert: department={} fiscalYear={} utilization={}%",
                budget.getDepartment(), budget.getFiscalYear(), percentage);
        }
    }

    private DepartmentUtilization toUtilization(DepartmentBudget budget) {
        BigDecimal percentage = utilization(budget.getSpentAmount(), budget.getAllocatedAmount());
        return new DepartmentUtilization(budget.getDepartment(), budget.getAllocatedAmount(),
            budget.getSpentAmount(), budget.getRemainingAmount(), percentage, status(percentage));
    }

    private BigDecimal utilization(BigDecimal spent, BigDecimal allocated) {
        if (allocated.signum() == 0) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return spent.multiply(new BigDecimal("100")).divide(allocated, 2, RoundingMode.HALF_UP);
    }

    private String status(BigDecimal percentage) {
        if (percentage.compareTo(NINETY_FIVE) >= 0) return "CRITICAL";
        if (percentage.compareTo(new BigDecimal("80")) >= 0) return "WATCH";
        return "HEALTHY";
    }

    private BudgetResponse toResponse(DepartmentBudget budget) {
        return new BudgetResponse(budget.getId(), budget.getDepartment(), budget.getFiscalYear(),
            budget.getAllocatedAmount(), budget.getSpentAmount(), budget.getRemainingAmount(),
            budget.getVersion(), budget.getCreatedAt());
    }

    private ExpenseResponse toResponse(Expense expense) {
        return new ExpenseResponse(expense.getId(), expense.getBudget().getId(), expense.getCategory(),
            expense.getAmount(), expense.getDescription(), expense.getSourceType().name(),
            expense.getSourceRef(), expense.getCreatedAt());
    }
}
