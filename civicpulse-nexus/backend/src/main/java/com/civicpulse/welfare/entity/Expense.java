package com.civicpulse.welfare.entity;

import com.civicpulse.welfare.WelfareTypes.ExpenseSourceType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "expense", indexes = {
    @Index(name = "idx_expense_budget_created", columnList = "budget_id,created_at"),
    @Index(name = "idx_expense_budget_category", columnList = "budget_id,category")
})
public class Expense {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "budget_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_expense_budget"))
    private DepartmentBudget budget;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 1000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private ExpenseSourceType sourceType;

    @Column(name = "source_ref", nullable = false, unique = true, length = 120)
    private String sourceRef;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Expense() {}

    public Expense(DepartmentBudget budget, String category, BigDecimal amount,
                   String description, ExpenseSourceType sourceType, String sourceRef) {
        this.budget = budget;
        this.category = category;
        this.amount = amount;
        this.description = description;
        this.sourceType = sourceType;
        this.sourceRef = sourceRef;
    }
    public Long getId() { return id; }
    public DepartmentBudget getBudget() { return budget; }
    public String getCategory() { return category; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public ExpenseSourceType getSourceType() { return sourceType; }
    public String getSourceRef() { return sourceRef; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
