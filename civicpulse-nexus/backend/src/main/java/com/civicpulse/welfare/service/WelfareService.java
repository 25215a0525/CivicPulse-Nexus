package com.civicpulse.welfare.service;

import com.civicpulse.entity.Citizen;
import com.civicpulse.repository.CitizenRepository;
import com.civicpulse.welfare.WelfareTypes.BeneficiaryStatus;
import com.civicpulse.welfare.WelfareTypes.DisbursementStatus;
import com.civicpulse.welfare.WelfareTypes.SchemeStatus;
import com.civicpulse.welfare.dto.WelfareDtos.BeneficiaryHistoryResponse;
import com.civicpulse.welfare.dto.WelfareDtos.BeneficiaryResponse;
import com.civicpulse.welfare.dto.WelfareDtos.EligibilityResponse;
import com.civicpulse.welfare.dto.WelfareDtos.EnrollmentRequest;
import com.civicpulse.welfare.dto.WelfareDtos.SchemeRequest;
import com.civicpulse.welfare.dto.WelfareDtos.SchemeResponse;
import com.civicpulse.welfare.dto.WelfareDtos.SchemeSummaryResponse;
import com.civicpulse.welfare.entity.Beneficiary;
import com.civicpulse.welfare.entity.BeneficiaryStatusHistory;
import com.civicpulse.welfare.entity.WelfareScheme;
import com.civicpulse.welfare.repository.BeneficiaryRepository;
import com.civicpulse.welfare.repository.BeneficiaryStatusHistoryRepository;
import com.civicpulse.welfare.repository.DisbursementRepository;
import com.civicpulse.welfare.repository.WelfareSchemeRepository;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WelfareService {
    private final WelfareSchemeRepository schemes;
    private final BeneficiaryRepository beneficiaries;
    private final BeneficiaryStatusHistoryRepository history;
    private final DisbursementRepository disbursements;
    private final CitizenRepository citizens;
    private final EligibilityService eligibility;
    private final WelfareAuditService audit;

    public WelfareService(WelfareSchemeRepository schemes, BeneficiaryRepository beneficiaries,
                          BeneficiaryStatusHistoryRepository history, DisbursementRepository disbursements,
                          CitizenRepository citizens, EligibilityService eligibility, WelfareAuditService audit) {
        this.schemes = schemes;
        this.beneficiaries = beneficiaries;
        this.history = history;
        this.disbursements = disbursements;
        this.citizens = citizens;
        this.eligibility = eligibility;
        this.audit = audit;
    }

    @Transactional
    public SchemeResponse createScheme(SchemeRequest request) {
        validateSchemeDatesAndAges(request);
        if (schemes.existsByCodeIgnoreCase(request.code().trim())) {
            throw new IllegalStateException("A welfare scheme with this code already exists.");
        }
        WelfareScheme scheme = new WelfareScheme();
        scheme.setCode(request.code().trim().toUpperCase(Locale.ROOT));
        scheme.setName(request.name().trim());
        scheme.setDepartment(request.department().trim());
        scheme.setDescription(request.description());
        scheme.setAllocatedBudget(request.allocatedBudget());
        scheme.setBenefitAmount(request.benefitAmount());
        scheme.setMinAge(request.minAge());
        scheme.setMaxAge(request.maxAge());
        scheme.setMaxAnnualIncome(request.maxAnnualIncome());
        scheme.setAllowedWards(request.allowedWards().stream().distinct().toList());
        scheme.setStartDate(request.startDate());
        scheme.setEndDate(request.endDate());
        WelfareScheme saved = schemes.save(scheme);
        audit.record("CREATED", "WelfareScheme", saved.getId(), "Created scheme " + saved.getCode());
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<SchemeResponse> listSchemes() {
        return schemes.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
            .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SchemeResponse getScheme(Long id) { return toResponse(findScheme(id)); }

    @Transactional
    public SchemeResponse activate(Long id) {
        WelfareScheme scheme = lockScheme(id);
        if (scheme.getStatus() != SchemeStatus.DRAFT) {
            throw new IllegalStateException("Only a draft scheme can be activated.");
        }
        scheme.setStatus(SchemeStatus.ACTIVE);
        audit.record("ACTIVATED", "WelfareScheme", id, "Scheme activated.");
        return toResponse(scheme);
    }

    @Transactional
    public SchemeResponse close(Long id) {
        WelfareScheme scheme = lockScheme(id);
        if (scheme.getStatus() != SchemeStatus.ACTIVE) {
            throw new IllegalStateException("Only an active scheme can be closed.");
        }
        scheme.setStatus(SchemeStatus.CLOSED);
        audit.record("CLOSED", "WelfareScheme", id, "Scheme closed.");
        return toResponse(scheme);
    }

    @Transactional(readOnly = true)
    public EligibilityResponse checkEligibility(Long schemeId, String citizenId, BigDecimal declaredIncome) {
        return eligibility.check(findScheme(schemeId), citizenId, declaredIncome);
    }

    @Transactional(readOnly = true)
    public SchemeSummaryResponse summary(Long id) {
        WelfareScheme scheme = findScheme(id);
        BigDecimal paid = disbursements.sumAmountsBySchemeAndStatuses(id, List.of(DisbursementStatus.PAID));
        BigDecimal pending = disbursements.sumAmountsBySchemeAndStatuses(id, List.of(DisbursementStatus.PENDING));
        return new SchemeSummaryResponse(toResponse(scheme), beneficiaries.countByScheme_Id(id),
            beneficiaries.countByScheme_IdAndStatus(id, BeneficiaryStatus.ACTIVE), paid, pending,
            scheme.getAllocatedBudget().subtract(paid).subtract(pending));
    }

    @Transactional
    public BeneficiaryResponse enroll(Long schemeId, EnrollmentRequest request) {
        WelfareScheme scheme = lockScheme(schemeId);
        if (beneficiaries.existsByScheme_IdAndCitizen_Id(schemeId, request.citizenId())) {
            throw new IllegalStateException("This citizen is already enrolled in the scheme.");
        }
        Citizen citizen = citizens.findById(request.citizenId())
            .orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + request.citizenId()));
        EligibilityResponse result = eligibility.check(scheme, request.citizenId(), request.declaredIncome());
        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setScheme(scheme);
        beneficiary.setCitizen(citizen);
        beneficiary.setCitizenName(citizen.getFullName());
        beneficiary.setDeclaredIncome(request.declaredIncome());
        beneficiary.setStatus(BeneficiaryStatus.APPLIED);
        Beneficiary saved = beneficiaries.save(beneficiary);
        String actor = currentActor();
        history.save(new BeneficiaryStatusHistory(saved, null, BeneficiaryStatus.APPLIED,
            actor, "Enrollment submitted."));
        saved.setStatus(result.eligible() ? BeneficiaryStatus.ELIGIBLE : BeneficiaryStatus.REJECTED);
        saved.setRejectionReason(result.eligible() ? null : String.join(" ", result.failedReasons()));
        history.save(new BeneficiaryStatusHistory(saved, BeneficiaryStatus.APPLIED, saved.getStatus(), actor,
            result.eligible() ? "Eligibility verified." : saved.getRejectionReason()));
        audit.record("ENROLLED", "Beneficiary", saved.getId(),
            "Citizen " + request.citizenId() + " enrolled in scheme " + schemeId);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<BeneficiaryResponse> listBeneficiaries(Long schemeId, BeneficiaryStatus status,
                                                       String query, int page, int size) {
        validatePage(page, size);
        PageRequest request = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "enrolledAt"));
        Page<Beneficiary> result = beneficiaries.search(schemeId, status,
            query == null || query.isBlank() ? "" : query.trim(), request);
        return result.map(this::toResponse);
    }

    @Transactional
    public BeneficiaryResponse changeBeneficiaryStatus(Long id, BeneficiaryStatus nextStatus) {
        Beneficiary beneficiary = beneficiaries.findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Beneficiary not found: " + id));
        BeneficiaryStatus previous = beneficiary.getStatus();
        boolean valid = (previous == BeneficiaryStatus.ELIGIBLE && nextStatus == BeneficiaryStatus.ACTIVE)
            || (previous == BeneficiaryStatus.ACTIVE && nextStatus == BeneficiaryStatus.SUSPENDED)
            || (previous == BeneficiaryStatus.SUSPENDED && nextStatus == BeneficiaryStatus.ACTIVE);
        if (!valid) throw new IllegalStateException("Invalid beneficiary status transition: " + previous + " to " + nextStatus);
        beneficiary.setStatus(nextStatus);
        String actor = currentActor();
        history.save(new BeneficiaryStatusHistory(beneficiary, previous, nextStatus, actor, "Status changed."));
        audit.record("STATUS_CHANGED", "Beneficiary", id, previous + " -> " + nextStatus);
        return toResponse(beneficiary);
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryHistoryResponse> beneficiaryHistory(Long id) {
        if (!beneficiaries.existsById(id)) throw new EntityNotFoundException("Beneficiary not found: " + id);
        return history.findByBeneficiary_IdOrderByCreatedAtAsc(id).stream()
            .map(item -> new BeneficiaryHistoryResponse(item.getId(), item.getPreviousStatus(),
                item.getNewStatus(), item.getActor(), item.getDetails(), item.getCreatedAt())).toList();
    }

    private void validateSchemeDatesAndAges(SchemeRequest request) {
        if (request.minAge() > request.maxAge()) throw new IllegalArgumentException("minAge must not exceed maxAge.");
        if (request.startDate().isAfter(request.endDate())) throw new IllegalArgumentException("startDate must not be after endDate.");
        if (request.allowedWards().stream().distinct().count() != request.allowedWards().size()) {
            throw new IllegalArgumentException("allowedWards must not contain duplicates.");
        }
    }

    private WelfareScheme findScheme(Long id) {
        return schemes.findById(id).orElseThrow(() -> new EntityNotFoundException("Welfare scheme not found: " + id));
    }

    private WelfareScheme lockScheme(Long id) {
        return schemes.findByIdForUpdate(id).orElseThrow(() -> new EntityNotFoundException("Welfare scheme not found: " + id));
    }

    private String currentActor() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated() ? "system" : authentication.getName();
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100.");
    }

    private SchemeResponse toResponse(WelfareScheme scheme) {
        return new SchemeResponse(scheme.getId(), scheme.getCode(), scheme.getName(), scheme.getDepartment(),
            scheme.getDescription(), scheme.getAllocatedBudget(), scheme.getBenefitAmount(), scheme.getMinAge(),
            scheme.getMaxAge(), scheme.getMaxAnnualIncome(), List.copyOf(scheme.getAllowedWards()),
            scheme.getStatus(), scheme.getStartDate(), scheme.getEndDate(), scheme.getCreatedAt());
    }

    private BeneficiaryResponse toResponse(Beneficiary beneficiary) {
        return new BeneficiaryResponse(beneficiary.getId(), beneficiary.getSchemeId(), beneficiary.getCitizenId(),
            beneficiary.getCitizenName(), beneficiary.getDeclaredIncome(), beneficiary.getStatus(),
            beneficiary.getRejectionReason(), beneficiary.getEnrolledAt());
    }
}
