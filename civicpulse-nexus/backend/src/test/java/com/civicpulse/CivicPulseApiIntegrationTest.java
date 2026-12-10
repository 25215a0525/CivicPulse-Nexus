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

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CivicPulseApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper mapper;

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
        mvc.perform(get("/api/escalations")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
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
}
