package com.civicpulse.reporting.repository;

import com.civicpulse.reporting.entity.DashboardMetric;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DashboardMetricRepository extends JpaRepository<DashboardMetric, UUID> {
    Optional<DashboardMetric> findByMetricNameAndRecordedOn(String metricName, LocalDate recordedOn);
    List<DashboardMetric> findByRecordedOn(LocalDate recordedOn);
    List<DashboardMetric> findByRecordedOnBetween(LocalDate from, LocalDate to);

    @Query("select sum(metric.metricValue) from DashboardMetric metric where metric.metricName = :name")
    BigDecimal sumByName(@Param("name") String name);
}
