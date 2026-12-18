package com.civicpulse.welfare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "department_budget",
    uniqueConstraints = @UniqueConstraint(name = "uk_budget_department_year",
        columnNames = {"department", "fiscal_year"}),
    indexes = @Index(name = "idx_budget_fiscal_year", columnList = "fiscal_year"))
public class DepartmentBudget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String department;

    @Column(name = "fiscal_year", nullable = false, length = 7)
    private String fiscalYear;

    @Column(name = "allocated_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal allocatedAmount;

    @Column(name = "spent_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal spentAmount = BigDecimal.ZERO;

    @Version
    @Column(nullable = false)
    private Long version;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected DepartmentBudget() {}

    public DepartmentBudget(String department, String fiscalYear, BigDecimal allocatedAmount) {
        this.department = department.trim().toUpperCase(Locale.ROOT);
        this.fiscalYear = fiscalYear;
        this.allocatedAmount = allocatedAmount;
        this.spentAmount = BigDecimal.ZERO;
    }
    public Long getId() { return id; }
    public String getDepartment() { return department; }
    public String getFiscalYear() { return fiscalYear; }
    public BigDecimal getAllocatedAmount() { return allocatedAmount; }
    public BigDecimal getSpentAmount() { return spentAmount; }
    public void addSpentAmount(BigDecimal amount) { this.spentAmount = this.spentAmount.add(amount); }
    public BigDecimal getRemainingAmount() { return allocatedAmount.subtract(spentAmount); }
    public Long getVersion() { return version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
