package com.civicpulse.reporting.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "dashboard_metrics",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_dashboard_metric_name_recorded_on",
        columnNames = {"metric_name", "recorded_on"}))
public class DashboardMetric {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "metric_name", nullable = false, length = 120)
    private String metricName;

    @Column(name = "metric_value", nullable = false, precision = 19, scale = 2)
    private BigDecimal metricValue = BigDecimal.ZERO;

    @Column(name = "recorded_on", nullable = false)
    private LocalDate recordedOn;

    protected DashboardMetric() {}

    public DashboardMetric(String metricName, LocalDate recordedOn) {
        this.metricName = metricName;
        this.recordedOn = recordedOn;
    }

    public void add(BigDecimal amount) {
        metricValue = metricValue.add(amount);
    }

    public UUID getId() { return id; }
    public String getMetricName() { return metricName; }
    public BigDecimal getMetricValue() { return metricValue; }
    public LocalDate getRecordedOn() { return recordedOn; }
}
