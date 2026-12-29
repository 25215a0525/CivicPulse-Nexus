package com.civicpulse.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.civicpulse.reporting.repository.ReportingEventRepository;
import com.civicpulse.reporting.service.ReportingEventProcessor;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
class ReportingEventProcessorTest {
    @Autowired private ReportingEventProcessor processor;
    @Autowired private ReportingEventRepository events;

    @Test
    @Transactional
    void persistsAllSixEventTypesAndDeduplicatesRedelivery() {
        String timestamp = LocalDate.now().atTime(10, 0).toString();
        processor.process("grievance-filed", "GRV-1",
            "{\"grievanceId\":\"GRV-1\",\"department\":\"Water Dept\",\"createdAt\":\"" + timestamp + "\"}");
        processor.process("grievance-escalated", "GRV-1:1",
            "{\"grievanceId\":\"GRV-1\",\"department\":\"Water Dept\",\"escalatedAt\":\"" + timestamp + "\"}");
        processor.process("grievance-resolved", "GRV-1", "GRV-1:Water Dept:true:4");
        processor.process("certificate-issued", "CERT-1", "CERT-1:50.00");
        processor.process("application-submitted", "APP-1",
            "{\"applicationId\":\"APP-1\",\"department\":\"Water Dept\",\"submittedAt\":\"" + timestamp + "\"}");
        processor.process("welfare-disbursed", "PAY-1",
            "{\"disbursementId\":1,\"department\":\"Welfare\",\"amount\":2500.00,\"paidAt\":\"" + timestamp + "\"}");
        processor.process("grievance-filed", "GRV-1",
            "{\"grievanceId\":\"GRV-1\",\"department\":\"Water Dept\",\"createdAt\":\"" + timestamp + "\"}");

        assertEquals(6, events.count());
        assertEquals(1, events.findAll().stream()
            .filter(event -> event.getEventType().equals("grievance-filed")).count());
    }
}
