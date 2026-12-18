package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.entity.DepartmentBudget;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DepartmentBudgetRepository extends JpaRepository<DepartmentBudget, Long> {
    boolean existsByDepartmentIgnoreCaseAndFiscalYear(String department, String fiscalYear);
    List<DepartmentBudget> findByFiscalYearOrderByDepartmentAsc(String fiscalYear);
    Optional<DepartmentBudget> findByDepartmentIgnoreCaseAndFiscalYear(String department, String fiscalYear);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from DepartmentBudget b where b.id = :id")
    Optional<DepartmentBudget> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from DepartmentBudget b where lower(b.department) = lower(:department) and b.fiscalYear = :fiscalYear")
    Optional<DepartmentBudget> findByDepartmentAndFiscalYearForUpdate(
        @Param("department") String department, @Param("fiscalYear") String fiscalYear);
}
