package com.civicpulse.reporting.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "department_stats")
public class DepartmentStat {
    @Id
    @Column(name = "department", nullable = false, length = 120)
    private String department;

    @Column(name = "resolved_count", nullable = false)
    private long resolvedCount;

    @Column(name = "within_sla_count", nullable = false)
    private long withinSlaCount;

    @Column(name = "total_hours", nullable = false)
    private long totalHours;

    protected DepartmentStat() {}

    public DepartmentStat(String department) {
        this.department = department;
    }

    public void addResolution(boolean withinSla, long hours) {
        resolvedCount++;
        if (withinSla) withinSlaCount++;
        totalHours += hours;
    }

    public String getDepartment() { return department; }
    public long getResolvedCount() { return resolvedCount; }
    public long getWithinSlaCount() { return withinSlaCount; }
    public long getTotalHours() { return totalHours; }
}
