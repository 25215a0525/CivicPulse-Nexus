package com.civicpulse.reporting;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.civicpulse.reporting.service.ReportingEventProcessor;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReportsApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ReportingEventProcessor processor;

    @Test
    @Transactional
    void calculatesAllKpisAndProtectsReportingApi() throws Exception {
        String timestamp = LocalDate.now().atTime(9, 0).toString();
        processor.process("grievance-filed", "GRV-A",
            "{\"department\":\"Water Dept\",\"createdAt\":\"" + timestamp + "\"}");
        processor.process("grievance-filed", "GRV-B",
            "{\"department\":\"Water Dept\",\"createdAt\":\"" + timestamp + "\"}");
        processor.process("grievance-resolved", "GRV-A", "GRV-A:Water Dept:true:24");
        processor.process("certificate-issued", "CERT-A", "CERT-A:50.00");
        processor.process("welfare-disbursed", "PAY-A",
            "{\"department\":\"Welfare\",\"amount\":1000.00,\"paidAt\":\"" + timestamp + "\"}");
        mvc.perform(post("/api/reports/feedback").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"citizenId\":\"CTZ-TEST-1\",\"rating\":5,\"remarks\":\"Helpful service\"}"))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/reports/feedback").with(jwt()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"rating\":6}"))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/reports/summary"))
            .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reports/summary").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.citizenSatisfaction").value(5.0))
            .andExpect(jsonPath("$.serviceSla").value(100.0))
            .andExpect(jsonPath("$.revenueCollected").value(50.0))
            .andExpect(jsonPath("$.welfareDisbursed").value(1000.0))
            .andExpect(jsonPath("$.resolutionRate").value(50.0))
            .andExpect(jsonPath("$.mttrHours").value(24.0));
        mvc.perform(get("/api/reports/trend?days=7").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(7));
        mvc.perform(get("/api/reports/trend?days=0").with(jwt()))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/reports/departments").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].department").value("Water Dept"))
            .andExpect(jsonPath("$[0].filed").value(2))
            .andExpect(jsonPath("$[0].resolved").value(1));
        mvc.perform(get("/api/reports/today").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.resolutionRate").value(50.0));
        mvc.perform(get("/api/reports/export").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("department-report.csv")))
            .andExpect(content().contentTypeCompatibleWith("text/csv"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("department,filed,resolved")));
    }

    @Test
    @Transactional
    void returnsZeroForEmptyKpiDenominators() throws Exception {
        mvc.perform(get("/api/reports/summary").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.citizenSatisfaction").value(0.0))
            .andExpect(jsonPath("$.serviceSla").value(0.0))
            .andExpect(jsonPath("$.revenueCollected").value(0.0))
            .andExpect(jsonPath("$.welfareDisbursed").value(0.0))
            .andExpect(jsonPath("$.resolutionRate").value(0.0))
            .andExpect(jsonPath("$.mttrHours").value(0.0));
    }
}
