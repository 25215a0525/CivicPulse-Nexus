package com.civicpulse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.civicpulse.entity.ApplicationDocument;
import com.civicpulse.entity.Citizen;
import com.civicpulse.entity.CitizenService;
import com.civicpulse.entity.MunicipalApplication;
import com.civicpulse.dto.ApplicationRequest;
import com.civicpulse.repository.ApplicationDocumentRepository;
import com.civicpulse.repository.CitizenRepository;
import com.civicpulse.repository.CitizenServiceRepository;
import com.civicpulse.repository.MunicipalApplicationRepository;
import com.civicpulse.service.CertificateServiceManager;
import com.civicpulse.service.MunicipalApplicationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Milestone4EventIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CitizenRepository citizens;
    @Autowired private CitizenServiceRepository services;
    @Autowired private MunicipalApplicationRepository applications;
    @Autowired private ApplicationDocumentRepository documents;
    @Autowired private CertificateServiceManager certificates;
    @Autowired private MunicipalApplicationService applicationService;

    @Test
    @Transactional
    void enqueuesOneResolvedEventAndRejectsASecondResolution() throws Exception {
        String request = """
            {"citizenId":"CTZ-2024-1247","category":"Water Supply","description":"Event test grievance",
             "location":"Test Road","severity":"High","status":"In Progress",
             "assignedDepartment":"Water Dept","slaDeadline":"2099-12-31","escalationLevel":1,
             "resolutionDetails":"","eta":""}
            """;
        MvcResult created = mvc.perform(post("/api/grievances")
                .with(user("officer").roles("OFFICER"))
                .contentType("application/json").content(request))
            .andExpect(status().isCreated())
            .andReturn();
        String grievanceId = mapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        var filedEvent = jdbc.queryForMap(
            "select topic, payload from domain_event_outbox where event_key = ?",
            "grievance-filed:" + grievanceId);
        assertEquals("grievance-filed", filedEvent.get("topic"));
        assertEquals("Water Dept", mapper.readTree((String) filedEvent.get("payload")).get("department").asText());

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/grievances/{id}/escalate", grievanceId)
                .with(user("officer").roles("OFFICER"))
                .contentType("application/json").content("{\"reason\":\"Escalation event test\"}"))
            .andExpect(status().isOk());
        var escalation = jdbc.queryForMap(
            "select topic, payload from domain_event_outbox where event_key = ?",
            "grievance-escalated:" + grievanceId + ":2");
        assertEquals("grievance-escalated", escalation.get("topic"));
        assertEquals(2, mapper.readTree((String) escalation.get("payload")).get("escalationLevel").asInt());

        String resolved = request.replace("\"In Progress\"", "\"Resolved\"")
            .replace("\"resolutionDetails\":\"\"", "\"resolutionDetails\":\"Repair completed\"");
        mvc.perform(put("/api/grievances/{id}", grievanceId)
                .with(user("officer").roles("OFFICER"))
                .contentType("application/json").content(resolved))
            .andExpect(status().isOk());

        var event = jdbc.queryForMap(
            "select topic, payload from domain_event_outbox where event_key = ?",
            "grievance-resolved:" + grievanceId);
        assertEquals("grievance-resolved", event.get("topic"));
        String[] parts = ((String) event.get("payload")).split(":", -1);
        assertEquals(4, parts.length);
        assertEquals(grievanceId, parts[0]);
        assertEquals("Water Dept", parts[1]);
        assertEquals("true", parts[2]);
        assertTrue(Long.parseLong(parts[3]) >= 0);

        mvc.perform(put("/api/grievances/{id}", grievanceId)
                .with(user("officer").roles("OFFICER"))
                .contentType("application/json").content(resolved))
            .andExpect(status().isConflict());
        assertEquals(1, jdbc.queryForObject(
            "select count(*) from domain_event_outbox where event_key = ?",
            Integer.class, "grievance-resolved:" + grievanceId));
    }

    @Test
    @Transactional
    void enqueuesOneCertificateEventWithTheGuideFee() {
        Citizen citizen = citizens.findById("CTZ-2026-1001").orElseThrow();
        CitizenService service = services.findByName("Birth Certificate").orElseThrow();
        MunicipalApplication application = new MunicipalApplication();
        application.setId("M4-" + UUID.randomUUID().toString().substring(0, 20));
        application.setCitizen(citizen);
        application.setService(service);
        application.setApplicantName(citizen.getFullName());
        application.setAddress(citizen.getAddress());
        application.setStatus("Approved");
        application.setWorkflowStage("Certificate/Permit Generation");
        application.setApplicationDate(LocalDate.now());
        application.setCreatedAt(LocalDateTime.now());
        application = applications.saveAndFlush(application);

        ApplicationDocument document = new ApplicationDocument();
        document.setApplication(application);
        document.setDocumentType("Aadhaar Card");
        document.setFileName("verified-aadhaar.pdf");
        document.setContentType("application/pdf");
        document.setFileSize(128L);
        document.setStatus("Verified");
        document.setUploadedAt(LocalDateTime.now());
        document.setVerifiedAt(LocalDateTime.now());
        documents.saveAndFlush(document);

        var issued = certificates.generate(application.getId());
        var duplicate = certificates.generate(application.getId());
        assertEquals(issued.certificateNumber(), duplicate.certificateNumber());

        var event = jdbc.queryForMap(
            "select topic, payload from domain_event_outbox where event_key = ?",
            "certificate-issued:" + issued.certificateNumber());
        assertEquals("certificate-issued", event.get("topic"));
        assertEquals(issued.certificateNumber() + ":50.00", event.get("payload"));
        assertEquals(1, jdbc.queryForObject(
            "select count(*) from domain_event_outbox where event_key = ?",
            Integer.class, "certificate-issued:" + issued.certificateNumber()));
    }

    @Test
    @Transactional
    void enqueuesAnApplicationSubmittedEventWithPersistedApplicationDetails() throws Exception {
        Citizen citizen = citizens.findById("CTZ-2026-1001").orElseThrow();
        CitizenService service = services.findByName("Birth Certificate").orElseThrow();
        var application = applicationService.create(new ApplicationRequest(
            citizen.getId(), service.getName(), citizen.getFullName(), "9876543210",
            "reporting-test@example.invalid", "Test Address", 1, "Milestone 4 event test",
            LocalDate.now(), null, null, null, null, null, "Submitted"));

        var event = jdbc.queryForMap(
            "select topic, payload from domain_event_outbox where event_key = ?",
            "application-submitted:" + application.id());
        assertEquals("application-submitted", event.get("topic"));
        assertEquals(service.getName(),
            mapper.readTree((String) event.get("payload")).get("serviceName").asText());
        assertEquals(1, jdbc.queryForObject(
            "select count(*) from domain_event_outbox where event_key = ?",
            Integer.class, "application-submitted:" + application.id()));
    }
}
