package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.entity.Expense;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
    Optional<Expense> findBySourceRef(String sourceRef);
    List<Expense> findByBudget_IdOrderByCreatedAtDesc(Long budgetId);

    @Query("select e.category, sum(e.amount) from Expense e where e.budget.id = :budgetId group by e.category order by e.category")
    List<Object[]> sumByCategory(@Param("budgetId") Long budgetId);
}
