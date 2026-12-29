package com.civicpulse.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civicpulse.reporting.entity.DashboardMetric;
import com.civicpulse.reporting.entity.DepartmentStat;
import com.civicpulse.reporting.entity.Feedback;
import com.civicpulse.reporting.repository.DashboardMetricRepository;
import com.civicpulse.reporting.repository.DepartmentStatRepository;
import com.civicpulse.reporting.repository.FeedbackRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ReportingServicePersistenceTest {
    @LocalServerPort private int port;
    @Autowired private DashboardMetricRepository metrics;
    @Autowired private DepartmentStatRepository departments;
    @Autowired private FeedbackRepository feedback;

    @Test
    @Transactional
    void persistsReportingRowsAndRunsRepositoryQueries() {
        assertTrue(port > 0);
        LocalDate today = LocalDate.now();
        DashboardMetric metric = new DashboardMetric("grievances_filed", today);
        metric.add(new BigDecimal("12.50"));
        metrics.saveAndFlush(metric);

        assertEquals(new BigDecimal("12.50"), metrics.sumByName("grievances_filed"));
        assertEquals(1, metrics.findByRecordedOn(today).size());
        assertNotNull(metrics.findByMetricNameAndRecordedOn("grievances_filed", today).orElseThrow().getId());
        assertEquals(1, metrics.findByRecordedOnBetween(today, today).size());

        DepartmentStat department = new DepartmentStat("Water Dept");
        department.addResolution(true, 4);
        departments.saveAndFlush(department);
        assertEquals(1, departments.findById("Water Dept").orElseThrow().getWithinSlaCount());

        feedback.saveAndFlush(new Feedback("CTZ-TEST-1", 4, "Resolved promptly."));
        feedback.saveAndFlush(new Feedback("CTZ-TEST-2", 2, "Needs follow-up."));
        assertEquals(3.0, feedback.averageRating());
    }
}
