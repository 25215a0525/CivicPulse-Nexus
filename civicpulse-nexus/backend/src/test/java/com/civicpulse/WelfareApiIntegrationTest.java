package com.civicpulse;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.civicpulse.entity.Citizen;
import com.civicpulse.repository.CitizenRepository;
import com.civicpulse.welfare.WelfareTypes.BeneficiaryStatus;
import com.civicpulse.welfare.dto.WelfareDtos.BudgetRequest;
import com.civicpulse.welfare.entity.DepartmentBudget;
import com.civicpulse.welfare.entity.Beneficiary;
import com.civicpulse.welfare.entity.Disbursement;
import com.civicpulse.welfare.entity.WelfareScheme;
import com.civicpulse.welfare.events.DisbursementPaidEvent;
import com.civicpulse.welfare.repository.BeneficiaryRepository;
import com.civicpulse.welfare.repository.DepartmentBudgetRepository;
import com.civicpulse.welfare.repository.DisbursementOutboxRepository;
import com.civicpulse.welfare.repository.DisbursementRepository;
import com.civicpulse.welfare.repository.WelfareSchemeRepository;
import com.civicpulse.welfare.service.BudgetService;
import com.civicpulse.welfare.service.FiscalYear;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WelfareApiIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private CitizenRepository citizens;
    @Autowired private BeneficiaryRepository beneficiaries;
    @Autowired private DepartmentBudgetRepository budgets;
    @Autowired private DisbursementRepository disbursements;
    @Autowired private DisbursementOutboxRepository outbox;
    @Autowired private WelfareSchemeRepository schemes;
    @Autowired private BudgetService budgetService;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void rejectsRequestsWithoutAuthentication() throws Exception {
        mvc.perform(get("/api/welfare/schemes")).andExpect(status().isUnauthorized());
    }

    @Test
    void exposesSchemeBudgetExpenseAndReportReadRoutes() throws Exception {
        long schemeId = createActiveScheme("ROUTES-" + code(), "1000", "100", 18, 60, 30000);
        mvc.perform(get("/api/welfare/schemes").with(user("officer").roles("OFFICER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mvc.perform(get("/api/welfare/schemes/{id}", schemeId).with(user("officer").roles("OFFICER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get("/api/welfare/schemes/{id}/summary", schemeId)
                .with(user("commissioner").roles("COMMISSIONER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.beneficiaryCount").value(0));
        mvc.perform(put("/api/welfare/schemes/{id}/close", schemeId).with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));

        String year = FiscalYear.forDate(LocalDate.now());
        String department = "Routes " + code();
        String budgetBody = json(new BudgetRequest(department, year, new BigDecimal("500")));
        String budgetJson = mvc.perform(post("/api/budgets").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(budgetBody))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long budgetId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(budgetJson).get("id").asLong();
        mvc.perform(get("/api/budgets").with(user("officer").roles("OFFICER")).param("fiscalYear", year))
            .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        mvc.perform(post("/api/budgets/{id}/expenses", budgetId).with(user("commissioner").roles("COMMISSIONER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"category":"Program","amount":25,"description":"Route integration expense"}
                    """))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/budgets/{id}/expenses", budgetId).with(user("officer").roles("OFFICER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/budgets/{id}/categories", budgetId).with(user("officer").roles("OFFICER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].category").value("Program"));
        mvc.perform(get("/api/budgets/report").with(user("commissioner").roles("COMMISSIONER"))
                .param("fiscalYear", year))
            .andExpect(status().isOk()).andExpect(jsonPath("$.fiscalYear").value(year));
    }

    @Test
    void checksAllEligibilityRulesAndPersistsEnrollmentOnlyOnSubmit() throws Exception {
        String eligibleCitizen = citizen(LocalDate.of(1980, 4, 12), 4);
        String underageCitizen = citizen(LocalDate.of(2020, 4, 12), 5);
        String overageCitizen = citizen(LocalDate.of(1930, 4, 12), 4);
        String noDobCitizen = citizen(null, 4);
        long schemeId = createActiveScheme("ELIG-" + code(), "1000", "100", 18, 60, 30000);
        long beneficiaryCountBeforeDryRun = beneficiaries.count();

        mvc.perform(post("/api/welfare/schemes/{id}/eligibility", schemeId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"citizenId":"%s","declaredIncome":25000}
                    """.formatted(overageCitizen)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.eligible").value(false))
            .andExpect(jsonPath("$.failedReasons[0]").value(containsString("above the maximum age")));

        mvc.perform(post("/api/welfare/schemes/{id}/eligibility", schemeId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"citizenId":"%s","declaredIncome":25000}
                    """.formatted(eligibleCitizen)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.eligible").value(true))
            .andExpect(jsonPath("$.age").isNumber());
        assertEquals(beneficiaryCountBeforeDryRun, beneficiaries.count());

        mvc.perform(post("/api/welfare/schemes/{id}/eligibility", schemeId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"citizenId":"%s","declaredIncome":50000}
                    """.formatted(underageCitizen)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.eligible").value(false))
            .andExpect(jsonPath("$.failedReasons", hasSize(3)));

        mvc.perform(post("/api/welfare/schemes/{id}/eligibility", schemeId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"citizenId":"%s","declaredIncome":25000}
                    """.formatted(noDobCitizen)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.failedReasons[0]").value(containsString("date of birth")));

        mvc.perform(post("/api/welfare/schemes/{id}/enroll", schemeId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"citizenId":"%s","declaredIncome":25000}
                    """.formatted(eligibleCitizen)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("ELIGIBLE"));
        mvc.perform(post("/api/welfare/schemes/{id}/enroll", schemeId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"citizenId":"%s","declaredIncome":25000}
                    """.formatted(eligibleCitizen)))
            .andExpect(status().isConflict());
    }

    @Test
    void validatesBeneficiaryTransitionsAndRestrictsSchemeAdministration() throws Exception {
        String citizenId = citizen(LocalDate.of(1980, 1, 1), 4);
        long schemeId = createActiveScheme("STATUS-" + code(), "1000", "100", 18, 60, 30000);
        String beneficiaryJson = mvc.perform(post("/api/welfare/schemes/{id}/enroll", schemeId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"citizenId":"%s","declaredIncome":10000}
                    """.formatted(citizenId)))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        long beneficiaryId = new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(beneficiaryJson).get("id").asLong();

        mvc.perform(put("/api/welfare/beneficiaries/{id}/status", beneficiaryId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mvc.perform(get("/api/welfare/beneficiaries/{id}/history", beneficiaryId)
                .with(user("officer").roles("OFFICER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(3)));
        mvc.perform(put("/api/welfare/beneficiaries/{id}/status", beneficiaryId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"REJECTED\"}"))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/welfare/beneficiaries").with(user("officer").roles("OFFICER"))
                .param("schemeId", String.valueOf(schemeId)).param("status", "ACTIVE").param("q", "Welfare Test"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get("/api/welfare/beneficiaries").with(user("officer").roles("OFFICER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        mvc.perform(get("/api/welfare/beneficiaries").with(user("officer").roles("OFFICER"))
                .param("status", "ACTIVE"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        String deniedScheme = """
            {"code":"DENIED-%s","name":"Denied","department":"Welfare",
             "allocatedBudget":100,"benefitAmount":10,"minAge":18,"maxAge":60,
             "maxAnnualIncome":10000,"allowedWards":[4],
             "startDate":"2020-01-01","endDate":"2035-12-31"}
            """.formatted(code());
        mvc.perform(post("/api/welfare/schemes").with(user("citizen").roles("CITIZEN"))
                .contentType(MediaType.APPLICATION_JSON).content(deniedScheme))
            .andExpect(status().isForbidden());
    }

    @Test
    void checksSixPaymentRulesUsesSchemeAmountAndEnforcesFourEyesApproval() throws Exception {
        String citizenId = citizen(LocalDate.of(1980, 2, 1), 4);
        long schemeId = createActiveScheme("PAY-" + code(), "1000", "100", 18, 60, 30000);
        long beneficiaryId = enrollAndActivate(schemeId, citizenId);
        String period = LocalDate.now().toString().substring(0, 7);
        String request = """
            {"beneficiaryId":%d,"paymentPeriod":"%s","amount":1}
            """.formatted(beneficiaryId, period);

        mvc.perform(post("/api/welfare/disbursements/compliance")
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON).content(request))
            .andExpect(status().isOk()).andExpect(jsonPath("$.compliant").value(true))
            .andExpect(jsonPath("$.amount").value(100));

        String created = mvc.perform(post("/api/welfare/disbursements")
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON).content(request))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.amount").value(100)).andReturn().getResponse().getContentAsString();
        long paymentId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(created).get("id").asLong();

        mvc.perform(post("/api/welfare/disbursements/compliance")
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON).content(request))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.compliant").value(false))
            .andExpect(jsonPath("$.violations[0]").value(containsString("already exists")));
        mvc.perform(put("/api/welfare/disbursements/{id}/approve", paymentId)
                .with(user("officer").roles("COMMISSIONER")))
            .andExpect(status().isConflict());
        mvc.perform(put("/api/welfare/disbursements/{id}/approve", paymentId)
                .with(user("commissioner").roles("COMMISSIONER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"))
            .andExpect(jsonPath("$.reference").isNotEmpty())
            .andExpect(jsonPath("$.approvedBy").value("commissioner"));
        mvc.perform(get("/api/welfare/disbursements").with(user("commissioner").roles("COMMISSIONER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        var savedEvent = outbox.findByDisbursementId(paymentId).orElseThrow();
        assertTrue(savedEvent.getPublishedAt() == null);
        assertTrue(savedEvent.getPayload().contains("PAY-"));
        assertEquals(1, jdbc.queryForObject(
            "select count(*) from domain_event_outbox where event_key = ?",
            Integer.class, "welfare-disbursed:" + paymentId));
        assertEquals("welfare-disbursed", jdbc.queryForObject(
            "select topic from domain_event_outbox where event_key = ?",
            String.class, "welfare-disbursed:" + paymentId));
        assertTrue(beneficiaries.findById(beneficiaryId).orElseThrow().getStatus() == BeneficiaryStatus.ACTIVE);

        mvc.perform(post("/api/welfare/disbursements")
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"beneficiaryId":%d,"paymentPeriod":"%s"}
                    """.formatted(beneficiaryId, LocalDate.now().plusMonths(1).toString().substring(0, 7))))
            .andExpect(status().isUnprocessableEntity())
            .andExpect(jsonPath("$.violations[0]").value(containsString("future")));
    }

    @Test
    void reportsAllDisbursementComplianceViolations() throws Exception {
        String activeCitizenId = citizen(LocalDate.of(1980, 3, 5), 4);
        long schemeId = createActiveScheme("RULES-" + code(), "50", "100", 18, 60, 30000);
        long activeBeneficiaryId = enrollAndActivate(schemeId, activeCitizenId);
        String currentPeriod = LocalDate.now().toString().substring(0, 7);
        var beneficiary = beneficiaries.findById(activeBeneficiaryId).orElseThrow();
        var scheme = schemes.findById(schemeId).orElseThrow();
        disbursements.save(new Disbursement(beneficiary, scheme, new BigDecimal("100"),
            currentPeriod, "officer"));

        String duplicateAndAllocation = mvc.perform(post("/api/welfare/disbursements/compliance")
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"beneficiaryId":%d,"paymentPeriod":"%s"}
                    """.formatted(activeBeneficiaryId, currentPeriod)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var duplicateViolations = new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(duplicateAndAllocation).get("violations").toString();
        assertTrue(duplicateViolations.contains("already exists"));
        assertTrue(duplicateViolations.contains("insufficient"));

        LocalDate futureDate = LocalDate.now().plusDays(1);
        scheme.setStartDate(futureDate);
        scheme.setEndDate(futureDate.plusYears(1));
        schemes.save(scheme);
        String dateAndFuturePeriod = mvc.perform(post("/api/welfare/disbursements/compliance")
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"beneficiaryId":%d,"paymentPeriod":"%s"}
                    """.formatted(activeBeneficiaryId, LocalDate.now().plusMonths(1).toString().substring(0, 7))))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String dateViolations = new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(dateAndFuturePeriod).get("violations").toString();
        assertTrue(dateViolations.contains("outside the scheme dates"));
        assertTrue(dateViolations.contains("future"));

        String pendingCitizenId = citizen(LocalDate.of(1984, 1, 1), 4);
        Beneficiary pending = new Beneficiary();
        pending.setScheme(scheme);
        pending.setCitizen(citizens.findById(pendingCitizenId).orElseThrow());
        pending.setCitizenName("Pending Test Citizen");
        pending.setDeclaredIncome(new BigDecimal("1000"));
        pending.setStatus(BeneficiaryStatus.ELIGIBLE);
        long inactiveBeneficiaryId = beneficiaries.save(pending).getId();
        scheme.setStatus(com.civicpulse.welfare.WelfareTypes.SchemeStatus.CLOSED);
        schemes.save(scheme);
        String inactiveViolations = mvc.perform(post("/api/welfare/disbursements/compliance")
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"beneficiaryId":%d,"paymentPeriod":"%s"}
                    """.formatted(inactiveBeneficiaryId, currentPeriod)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String allViolations = new com.fasterxml.jackson.databind.ObjectMapper()
            .readTree(inactiveViolations).get("violations").toString();
        assertTrue(allViolations.contains("Beneficiary must be ACTIVE"));
        assertTrue(allViolations.contains("Scheme must be ACTIVE"));
        assertTrue(allViolations.contains("outside the scheme dates"));
        assertTrue(allViolations.contains("insufficient"));
    }

    @Test
    void supportsFailedPaymentRetryAndPreventsBudgetOverspend() throws Exception {
        String citizenId = citizen(LocalDate.of(1982, 1, 1), 4);
        long schemeId = createActiveScheme("RETRY-" + code(), "1000", "100", 18, 60, 30000);
        long beneficiaryId = enrollAndActivate(schemeId, citizenId);
        String period = LocalDate.now().toString().substring(0, 7);
        String paymentBody = """
            {"beneficiaryId":%d,"paymentPeriod":"%s"}
            """.formatted(beneficiaryId, period);
        String first = mvc.perform(post("/api/welfare/disbursements").with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON).content(paymentBody))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long firstId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(first).get("id").asLong();
        mvc.perform(put("/api/welfare/disbursements/{id}/fail", firstId)
                .with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Bank rejected the account.\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FAILED"));
        mvc.perform(post("/api/welfare/disbursements").with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON).content(paymentBody))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"));

        String year = FiscalYear.forDate(LocalDate.now());
        String department = "Test Department " + code();
        String budgetJson = json(new BudgetRequest(department, year, new BigDecimal("100")));
        String budgetResponse = mvc.perform(post("/api/budgets").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(budgetJson))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.spentAmount").value(0))
            .andReturn().getResponse().getContentAsString();
        long budgetId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(budgetResponse).get("id").asLong();

        mvc.perform(post("/api/budgets/{id}/expenses", budgetId).with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"category":"Office","amount":70,"description":"Supplies"}
                    """))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/budgets/{id}/expenses", budgetId).with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"category":"Office","amount":31,"description":"Exceeds remaining"}
                    """))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/budgets/{id}/expenses", budgetId).with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"category":"Office","amount":10,"description":"Reach watch threshold"}
                    """))
            .andExpect(status().isCreated());
        assertEquals("WATCH", budgetService.report(year).departments().stream()
            .filter(item -> item.department().equalsIgnoreCase(department)).findFirst().orElseThrow().status());
        mvc.perform(post("/api/budgets/{id}/expenses", budgetId).with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"category":"Office","amount":15,"description":"Reach critical threshold"}
                    """))
            .andExpect(status().isCreated());
        assertEquals("CRITICAL", budgetService.report(year).departments().stream()
            .filter(item -> item.department().equalsIgnoreCase(department)).findFirst().orElseThrow().status());
        mvc.perform(post("/api/budgets/{id}/expenses", budgetId).with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"category":"Office","amount":6,"description":"Over remaining amount"}
                    """))
            .andExpect(status().isConflict());
        mvc.perform(post("/api/budgets").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(budgetJson))
            .andExpect(status().isConflict());
    }

    @Test
    void recordsPaidEventIdempotentlyAndReportsUtilizationThresholds() throws Exception {
        String year = FiscalYear.forDate(LocalDate.now());
        String department = "Event Department " + code();
        DepartmentBudget budget = budgets.save(new DepartmentBudget(department, year, new BigDecimal("100")));
        DisbursementPaidEvent event = new DisbursementPaidEvent(17L, "PAY-EVENT-" + code(),
            4L, "SCHEME-EVENT", department, year, 3L, "CITIZEN-EVENT",
            new BigDecimal("120"), java.time.LocalDateTime.now());
        budgetService.recordDisbursementExpense(event);
        budgetService.recordDisbursementExpense(event);
        DepartmentBudget updated = budgets.findById(budget.getId()).orElseThrow();
        assertEquals(new BigDecimal("120.00"), updated.getSpentAmount());
        assertEquals(new BigDecimal("120.00"), budgetService.report(year).departments().stream()
            .filter(item -> item.department().equalsIgnoreCase(department)).findFirst().orElseThrow().spentAmount());
        assertEquals("CRITICAL", budgetService.report(year).departments().stream()
            .filter(item -> item.department().equalsIgnoreCase(department)).findFirst().orElseThrow().status());

        DepartmentBudget zero = budgets.save(new DepartmentBudget("Zero " + code(), year, BigDecimal.ZERO));
        assertEquals(BigDecimal.ZERO.setScale(2), budgetService.report(year).departments().stream()
            .filter(item -> item.department().equals(zero.getDepartment())).findFirst().orElseThrow()
            .utilizationPercentage());
    }

    private long createActiveScheme(String schemeCode, String allocation, String benefit,
                                    int minimumAge, int maximumAge, int incomeLimit) throws Exception {
        String body = """
            {"code":"%s","name":"Support scheme %s","department":"Welfare Department",
             "description":"Integration test scheme","allocatedBudget":%s,"benefitAmount":%s,
             "minAge":%d,"maxAge":%d,"maxAnnualIncome":%d,"allowedWards":[4],
             "startDate":"2020-01-01","endDate":"2035-12-31"}
            """.formatted(schemeCode, schemeCode, allocation, benefit, minimumAge, maximumAge, incomeLimit);
        String response = mvc.perform(post("/api/welfare/schemes").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long schemeId = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("id").asLong();
        mvc.perform(put("/api/welfare/schemes/{id}/activate", schemeId).with(user("admin").roles("ADMIN")))
            .andExpect(status().isOk());
        return schemeId;
    }

    private long enrollAndActivate(long schemeId, String citizenId) throws Exception {
        String body = """
            {"citizenId":"%s","declaredIncome":10000}
            """.formatted(citizenId);
        String response = mvc.perform(post("/api/welfare/schemes/{id}/enroll", schemeId)
                .with(user("officer").roles("OFFICER")).contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = new com.fasterxml.jackson.databind.ObjectMapper().readTree(response).get("id").asLong();
        mvc.perform(put("/api/welfare/beneficiaries/{id}/status", id).with(user("officer").roles("OFFICER"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
            .andExpect(status().isOk());
        return id;
    }

    private String citizen(LocalDate dateOfBirth, int ward) {
        String suffix = code();
        String id = "W" + suffix;
        citizens.save(new Citizen(id, "Welfare Test " + suffix, dateOfBirth, "Unspecified",
            "9" + suffix.substring(0, 9), suffix + "@welfare.test", "Test Address", ward, false));
        return id;
    }

    private String code() { return UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(); }

    private String json(Object value) throws Exception {
        return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(value);
    }
}
