package com.civicpulse.welfare.controller;

import com.civicpulse.welfare.WelfareTypes.BeneficiaryStatus;
import com.civicpulse.welfare.dto.WelfareDtos.BeneficiaryHistoryResponse;
import com.civicpulse.welfare.dto.WelfareDtos.BeneficiaryResponse;
import com.civicpulse.welfare.dto.WelfareDtos.BeneficiaryStatusRequest;
import com.civicpulse.welfare.dto.WelfareDtos.ComplianceResponse;
import com.civicpulse.welfare.dto.WelfareDtos.DisbursementRequest;
import com.civicpulse.welfare.dto.WelfareDtos.DisbursementResponse;
import com.civicpulse.welfare.dto.WelfareDtos.EligibilityRequest;
import com.civicpulse.welfare.dto.WelfareDtos.EligibilityResponse;
import com.civicpulse.welfare.dto.WelfareDtos.EnrollmentRequest;
import com.civicpulse.welfare.dto.WelfareDtos.PaymentFailureRequest;
import com.civicpulse.welfare.dto.WelfareDtos.SchemeRequest;
import com.civicpulse.welfare.dto.WelfareDtos.SchemeResponse;
import com.civicpulse.welfare.dto.WelfareDtos.SchemeSummaryResponse;
import com.civicpulse.welfare.service.DisbursementService;
import com.civicpulse.welfare.service.WelfareService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class WelfareController {
    private final WelfareService welfare;
    private final DisbursementService disbursements;

    public WelfareController(WelfareService welfare, DisbursementService disbursements) {
        this.welfare = welfare;
        this.disbursements = disbursements;
    }

    @PostMapping("/welfare/schemes")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SchemeResponse> createScheme(@Valid @RequestBody SchemeRequest request) {
        SchemeResponse response = welfare.createScheme(request);
        return ResponseEntity.created(URI.create("/api/welfare/schemes/" + response.id())).body(response);
    }

    @GetMapping("/welfare/schemes")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public List<SchemeResponse> schemes() { return welfare.listSchemes(); }

    @GetMapping("/welfare/schemes/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public SchemeResponse scheme(@PathVariable Long id) { return welfare.getScheme(id); }

    @PutMapping("/welfare/schemes/{id}/activate")
    @PreAuthorize("hasRole('ADMIN')")
    public SchemeResponse activate(@PathVariable Long id) { return welfare.activate(id); }

    @PutMapping("/welfare/schemes/{id}/close")
    @PreAuthorize("hasRole('ADMIN')")
    public SchemeResponse close(@PathVariable Long id) { return welfare.close(id); }

    @GetMapping("/welfare/schemes/{id}/summary")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public SchemeSummaryResponse summary(@PathVariable Long id) { return welfare.summary(id); }

    @PostMapping("/welfare/schemes/{id}/eligibility")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public EligibilityResponse eligibility(@PathVariable Long id,
                                           @Valid @RequestBody EligibilityRequest request) {
        return welfare.checkEligibility(id, request.citizenId(), request.declaredIncome());
    }

    @PostMapping("/welfare/schemes/{id}/enroll")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<BeneficiaryResponse> enroll(@PathVariable Long id,
                                                       @Valid @RequestBody EnrollmentRequest request) {
        BeneficiaryResponse response = welfare.enroll(id, request);
        return ResponseEntity.created(URI.create("/api/welfare/beneficiaries/" + response.id())).body(response);
    }

    @GetMapping("/welfare/beneficiaries")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public Page<BeneficiaryResponse> beneficiaries(
        @RequestParam(required = false) Long schemeId,
        @RequestParam(required = false) BeneficiaryStatus status,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return welfare.listBeneficiaries(schemeId, status, q, page, size);
    }

    @PutMapping("/welfare/beneficiaries/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public BeneficiaryResponse changeBeneficiaryStatus(@PathVariable Long id,
                                                       @Valid @RequestBody BeneficiaryStatusRequest request) {
        return welfare.changeBeneficiaryStatus(id, request.status());
    }

    @GetMapping("/welfare/beneficiaries/{id}/history")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public List<BeneficiaryHistoryResponse> beneficiaryHistory(@PathVariable Long id) {
        return welfare.beneficiaryHistory(id);
    }

    @PostMapping("/welfare/disbursements/compliance")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public ComplianceResponse compliance(@Valid @RequestBody DisbursementRequest request) {
        return disbursements.check(request);
    }

    @PostMapping("/welfare/disbursements")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public ResponseEntity<DisbursementResponse> createDisbursement(
        @Valid @RequestBody DisbursementRequest request) {
        DisbursementResponse response = disbursements.create(request);
        return ResponseEntity.created(URI.create("/api/welfare/disbursements/" + response.id())).body(response);
    }

    @PutMapping("/welfare/disbursements/{id}/approve")
    @PreAuthorize("hasRole('COMMISSIONER')")
    public DisbursementResponse approveDisbursement(@PathVariable Long id) {
        return disbursements.approve(id);
    }

    @PutMapping("/welfare/disbursements/{id}/fail")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER')")
    public DisbursementResponse failDisbursement(@PathVariable Long id,
                                                 @Valid @RequestBody PaymentFailureRequest request) {
        return disbursements.fail(id, request.reason());
    }

    @GetMapping("/welfare/disbursements")
    @PreAuthorize("hasAnyRole('ADMIN','OFFICER','COMMISSIONER')")
    public List<DisbursementResponse> disbursements() { return disbursements.list(); }
}
