package com.civicpulse;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import com.civicpulse.service.GrievanceServiceManager;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.mock.web.MockMultipartFile;
import com.civicpulse.service.PermitServiceManager;
import com.civicpulse.service.LicenseServiceManager;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username="test-admin", roles={"ADMIN"})
class CivicPulseApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private GrievanceServiceManager grievanceService;
    @Autowired private PermitServiceManager permitService;
    @Autowired private LicenseServiceManager licenseService;

    @Test
    void managesCitizenGrievanceHistoryEscalationAndServiceApplication() throws Exception {
        String citizenJson = """
            {"fullName":"Asha Sharma","dateOfBirth":"1990-01-02","gender":"Female",
             "phoneNumber":"+91 90000 11111","email":"asha@example.com",
             "address":"18 Lake Road","wardNumber":7}
            """;
        MvcResult citizenResult = mvc.perform(post("/api/citizens").contentType(MediaType.APPLICATION_JSON).content(citizenJson))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.id").isNotEmpty()).andReturn();
        String citizenId = mapper.readTree(citizenResult.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(get("/api/citizens/{id}", citizenId)).andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Asha Sharma"));
        mvc.perform(post("/api/citizens").contentType(MediaType.APPLICATION_JSON)
            .content(citizenJson.replace("asha@example.com", "not-an-email"))).andExpect(status().isBadRequest());

        String grievanceJson = """
            {"citizenId":"%s","category":"Water Supply","description":"No water in the building",
             "location":"Lake Road","severity":"High","status":"In Progress",
             "assignedDepartment":"Water Dept","slaDeadline":"2099-12-31","escalationLevel":1,
             "resolutionDetails":"","eta":""}
            """.formatted(citizenId);
        MvcResult grievanceResult = mvc.perform(post("/api/grievances").contentType(MediaType.APPLICATION_JSON).content(grievanceJson))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.assignedDepartment").value("Water Dept")).andReturn();
        JsonNode grievance = mapper.readTree(grievanceResult.getResponse().getContentAsString());
        String grievanceId = grievance.get("id").asText();
        mvc.perform(get("/api/grievances/{id}/history", grievanceId)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(post("/api/grievances/{id}/escalate", grievanceId).contentType(MediaType.APPLICATION_JSON)
            .content("{\"reason\":\"Repeated disruption requires department leadership review.\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.escalationLevel").value(2)).andExpect(jsonPath("$.status").value("Escalated"));
        mvc.perform(get("/api/escalations")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(1))));
        mvc.perform(get("/api/grievances/{id}/history", grievanceId)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));

        String applicationJson = """
            {"citizenId":"%s","serviceName":"Birth Certificate","status":"Submitted","notes":"Demo request"}
            """.formatted(citizenId);
        MvcResult applicationResult = mvc.perform(post("/api/services/applications").contentType(MediaType.APPLICATION_JSON).content(applicationJson))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.serviceName").value("Birth Certificate")).andReturn();
        String applicationId = mapper.readTree(applicationResult.getResponse().getContentAsString()).get("id").asText();
        mvc.perform(put("/api/services/applications/{id}", applicationId).contentType(MediaType.APPLICATION_JSON)
            .content(applicationJson.replace("\"Submitted\"", "\"Completed\"")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("Completed"));
        mvc.perform(get("/api/sla/summary")).andExpect(status().isOk()).andExpect(jsonPath("$.totalGrievances").isNumber());
        mvc.perform(get("/api/sla/overdue")).andExpect(status().isOk());
    }

    @Test
    void seedsAndGeneratesMilestoneTwoReferenceCertificate() throws Exception {
        mvc.perform(get("/api/applications"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray());
        mvc.perform(get("/api/applications/APP-2024-1247"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.applicantName").value("Priya Sharma"))
            .andExpect(jsonPath("$.childName").value("Aarav"))
            .andExpect(jsonPath("$.status").value("Approved"));

        mvc.perform(get("/api/documents").param("applicationId", "APP-2024-1247"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].status").value("Verified"));

        mvc.perform(post("/api/certificates/generate/APP-2024-1247"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.certificateNumber").value("BC-2024-1247"));

        MvcResult certificateList = mvc.perform(get("/api/certificates"))
            .andExpect(status().isOk()).andReturn();
        Long certificateId = mapper.readTree(certificateList.getResponse().getContentAsString()).get(0).get("id").asLong();
        mvc.perform(get("/api/certificates/download/{id}", certificateId))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", "application/pdf"));

        mvc.perform(get("/api/permits")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(5)));
        mvc.perform(get("/api/licenses")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(5)));
        mvc.perform(get("/api/dashboard/summary")).andExpect(status().isOk()).andExpect(jsonPath("$.recentApplications").isArray());
    }

    @Test
    void completesMilestoneOneCitizenAndGrievanceRules() throws Exception {
        String citizenJson = """
            {"fullName":"Bina Rao","dateOfBirth":"1992-03-10","gender":"Female",
             "phoneNumber":"+91 91234 56789","email":"bina@example.com",
             "address":"4 Park Road","wardNumber":8}
            """;
        MvcResult result = mvc.perform(post("/api/citizens").contentType(MediaType.APPLICATION_JSON).content(citizenJson))
            .andExpect(status().isCreated()).andReturn();
        String citizenId = mapper.readTree(result.getResponse().getContentAsString()).get("id").asText();

        mvc.perform(post("/api/citizens").contentType(MediaType.APPLICATION_JSON).content(citizenJson))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("email")));

        String grievanceJson = """
            {"citizenId":"%s","category":"Water Supply","description":"Severe leak near the park",
             "location":"Park Road","severity":"Critical","status":"Submitted",
             "assignedDepartment":"","slaDeadline":null,"escalationLevel":1,
             "resolutionDetails":"","eta":""}
            """.formatted(citizenId);
        MvcResult grievanceResult = mvc.perform(post("/api/grievances").contentType(MediaType.APPLICATION_JSON).content(grievanceJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.assignedDepartment").value("Water Dept"))
            .andReturn();
        JsonNode grievance = mapper.readTree(grievanceResult.getResponse().getContentAsString());
        String grievanceId = grievance.get("id").asText();
        java.time.LocalDate slaDeadline = java.time.LocalDate.parse(grievance.get("slaDeadline").asText());
        org.junit.jupiter.api.Assertions.assertEquals(java.time.LocalDate.now().plusDays(1), slaDeadline);

        mvc.perform(put("/api/grievances/{id}", grievanceId).contentType(MediaType.APPLICATION_JSON)
            .content(grievanceJson.replace("\"Submitted\"", "\"Resolved\"")))
            .andExpect(status().isConflict());

        mvc.perform(put("/api/grievances/{id}", grievanceId).contentType(MediaType.APPLICATION_JSON)
            .content(grievanceJson.replace("\"Submitted\"", "\"In Progress\"")))
            .andExpect(status().isOk());

        mvc.perform(put("/api/grievances/{id}", grievanceId).contentType(MediaType.APPLICATION_JSON)
            .content(grievanceJson.replace("\"Submitted\"", "\"In Progress\"").replace("\"In Progress\"", "\"Resolved\"")))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/grievances/search")
            .param("category", "Water Supply").param("severity", "Critical")
            .param("page", "0").param("size", "5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(1))));
    }

    @Test
    void automaticallyEscalatesOverdueGrievances() throws Exception {
        grievanceService.escalateOverdueGrievances();
        mvc.perform(get("/api/grievances/GRV-2024-847"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("Escalated"))
            .andExpect(jsonPath("$.escalationLevel").value(2));
    }

    @Test
    void validatesStoresHashesAndVerifiesDocuments() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("file", "identity.pdf", "application/pdf",
            "%PDF-1.7 test document".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        MvcResult upload = mvc.perform(multipart("/api/documents/upload")
                .file(pdf)
                .param("applicationId", "APP-2024-1247")
                .param("documentType", "Aadhaar Card"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sha256Hash").isString())
            .andReturn();
        Long documentId = mapper.readTree(upload.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(put("/api/documents/{id}/verify", documentId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("Verified"));

        mvc.perform(get("/api/documents/{id}/history", documentId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(org.hamcrest.Matchers.greaterThanOrEqualTo(2))));

        MockMultipartFile mismatched = new MockMultipartFile("file", "not-a-pdf.pdf", "application/pdf",
            "plain text with a pdf name".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/documents/upload")
                .file(mismatched)
                .param("applicationId", "APP-2024-1247")
                .param("documentType", "Aadhaar Card"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void generatesAndCryptographicallyVerifiesCertificates() throws Exception {
        MvcResult generated = mvc.perform(post("/api/certificates/generate/APP-2024-1247"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.certificateNumber").exists())
            .andExpect(jsonPath("$.digitalSignature").isString())
            .andExpect(jsonPath("$.signatureAlgorithm").value("SHA256withRSA"))
            .andReturn();
        String certificateNumber = mapper.readTree(generated.getResponse().getContentAsString())
            .get("certificateNumber").asText();

        mvc.perform(get("/api/certificates/verify/{number}", certificateNumber))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.certificateNumber").value(certificateNumber));
    }

    @Test
    @WithMockUser(username="citizen", roles={"CITIZEN"})
    void rejectsOfficerOperationsForCitizens() throws Exception {
        mvc.perform(post("/api/certificates/generate/APP-2024-1247"))
            .andExpect(status().isForbidden());
    }

    @Test
    void processesPermitAndLicenseRenewalRules() {
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> permitService.expirePermits());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> licenseService.expireLicenses());
    }
}
