package com.civicpulse.welfare.controller;

import com.civicpulse.welfare.dto.WelfareDtos.BudgetRequest;
import com.civicpulse.welfare.dto.WelfareDtos.BudgetResponse;
import com.civicpulse.welfare.dto.WelfareDtos.DepartmentUtilization;
import com.civicpulse.welfare.dto.WelfareDtos.ExpenseCategoryResponse;
import com.civicpulse.welfare.dto.WelfareDtos.ExpenseResponse;
import com.civicpulse.welfare.dto.WelfareDtos.ManualExpenseRequest;
import com.civicpulse.welfare.dto.WelfareDtos.UtilizationReport;
import com.civicpulse.welfare.service.BudgetService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BudgetController {
    private final BudgetService budgets;

    public BudgetController(BudgetService budgets) { this.budgets = budgets; }

    @PostMapping("/budgets")
    @PreAuthorize("hasAnyRole('ADMIN','COMMISSIONER')")
    public ResponseEntity<BudgetResponse> create(@Valid @RequestBody BudgetRequest request) {
        BudgetResponse response = budgets.createBudget(request);
        return ResponseEntity.created(URI.create("/api/budgets?fiscalYear=" + response.fiscalYear())).body(response);
    }

    @GetMapping("/budgets")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public List<BudgetResponse> list(@RequestParam(required = false) String fiscalYear) {
        return budgets.listBudgets(fiscalYear);
    }

    @PostMapping("/budgets/{id}/expenses")
    @PreAuthorize("hasAnyRole('ADMIN','COMMISSIONER')")
    public ResponseEntity<ExpenseResponse> addExpense(@PathVariable Long id,
                                                      @Valid @RequestBody ManualExpenseRequest request) {
        ExpenseResponse response = budgets.addManualExpense(id, request);
        return ResponseEntity.created(URI.create("/api/budgets/" + id + "/expenses/" + response.id())).body(response);
    }

    @GetMapping("/budgets/{id}/expenses")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public List<ExpenseResponse> expenses(@PathVariable Long id) { return budgets.listExpenses(id); }

    @GetMapping("/budgets/{id}/categories")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public List<ExpenseCategoryResponse> categories(@PathVariable Long id) { return budgets.categoryTotals(id); }

    @GetMapping("/budgets/report")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public UtilizationReport report(@RequestParam(required = false) String fiscalYear) {
        return budgets.report(fiscalYear);
    }
}
