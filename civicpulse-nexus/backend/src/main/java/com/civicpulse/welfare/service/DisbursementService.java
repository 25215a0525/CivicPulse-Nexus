package com.civicpulse.welfare.service;

import com.civicpulse.welfare.WelfareTypes.BeneficiaryStatus;
import com.civicpulse.welfare.WelfareTypes.DisbursementStatus;
import com.civicpulse.welfare.dto.WelfareDtos.ComplianceResponse;
import com.civicpulse.welfare.dto.WelfareDtos.DisbursementRequest;
import com.civicpulse.welfare.dto.WelfareDtos.DisbursementResponse;
import com.civicpulse.welfare.entity.Beneficiary;
import com.civicpulse.welfare.entity.Disbursement;
import com.civicpulse.welfare.entity.DisbursementOutbox;
import com.civicpulse.welfare.entity.WelfareScheme;
import com.civicpulse.welfare.events.DisbursementPaidEvent;
import com.civicpulse.service.DomainEventOutboxWriter;
import com.civicpulse.welfare.repository.BeneficiaryRepository;
import com.civicpulse.welfare.repository.DisbursementRepository;
import com.civicpulse.welfare.repository.DisbursementOutboxRepository;
import com.civicpulse.welfare.repository.WelfareSchemeRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DisbursementService {
    private final BeneficiaryRepository beneficiaries;
    private final WelfareSchemeRepository schemes;
    private final DisbursementRepository disbursements;
    private final DisbursementOutboxRepository outbox;
    private final WelfareAuditService audit;
    private final ObjectMapper objectMapper;
    private final DomainEventOutboxWriter domainEvents;

    public DisbursementService(BeneficiaryRepository beneficiaries, WelfareSchemeRepository schemes,
                               DisbursementRepository disbursements, DisbursementOutboxRepository outbox,
                               WelfareAuditService audit, ObjectMapper objectMapper, DomainEventOutboxWriter domainEvents) {
        this.beneficiaries = beneficiaries;
        this.schemes = schemes;
        this.disbursements = disbursements;
        this.outbox = outbox;
        this.audit = audit;
        this.objectMapper = objectMapper;
        this.domainEvents = domainEvents;
    }

    @Transactional(readOnly = true)
    public ComplianceResponse check(DisbursementRequest request) {
        Beneficiary beneficiary = findBeneficiary(request.beneficiaryId());
        return compliance(beneficiary, beneficiary.getScheme(), request.paymentPeriod());
    }

    @Transactional
    public DisbursementResponse create(DisbursementRequest request) {
        Beneficiary beneficiary = beneficiaries.findByIdForUpdate(request.beneficiaryId())
            .orElseThrow(() -> new EntityNotFoundException("Beneficiary not found: " + request.beneficiaryId()));
        WelfareScheme scheme = schemes.findByIdForUpdate(beneficiary.getSchemeId())
            .orElseThrow(() -> new EntityNotFoundException("Welfare scheme not found: " + beneficiary.getSchemeId()));
        ComplianceResponse compliance = compliance(beneficiary, scheme, request.paymentPeriod());
        if (!compliance.compliant()) {
            throw new WelfareComplianceException(compliance.violations());
        }
        Disbursement saved = disbursements.save(new Disbursement(
            beneficiary, scheme, scheme.getBenefitAmount(), request.paymentPeriod(), currentActor()));
        audit.record("CREATED", "Disbursement", saved.getId(),
            "Pending payment for beneficiary " + beneficiary.getId() + " and period " + request.paymentPeriod());
        return toResponse(saved);
    }

    @Transactional
    public DisbursementResponse approve(Long id) {
        Disbursement payment = disbursements.findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Disbursement not found: " + id));
        WelfareScheme scheme = schemes.findByIdForUpdate(payment.getScheme().getId())
            .orElseThrow(() -> new EntityNotFoundException("Welfare scheme not found: " + payment.getScheme().getId()));
        if (payment.getStatus() != DisbursementStatus.PENDING) {
            throw new IllegalStateException("Only pending disbursements can be approved.");
        }
        String actor = currentActor();
        if (payment.getCreatedBy().equals(actor)) {
            throw new IllegalStateException("The payment creator cannot approve their own disbursement.");
        }
        validateApprovalStillCompliant(payment, scheme);
        BigDecimal reservedAndPaid = disbursements.sumAmountsBySchemeAndStatuses(
            scheme.getId(), List.of(DisbursementStatus.PAID, DisbursementStatus.PENDING));
        if (reservedAndPaid.compareTo(scheme.getAllocatedBudget()) > 0) {
            throw new IllegalStateException("Scheme allocation is no longer sufficient to approve this disbursement.");
        }
        LocalDateTime paidAt = LocalDateTime.now();
        payment.setStatus(DisbursementStatus.PAID);
        payment.setReference("PAY-" + UUID.randomUUID().toString().replace("-", "").toUpperCase());
        payment.setApprovedBy(actor);
        payment.setPaidAt(paidAt);
        audit.record("APPROVED", "Disbursement", id, "Payment approved with reference " + payment.getReference());
        String fiscalYear = FiscalYear.forDate(paidAt.toLocalDate());
        DisbursementPaidEvent event = new DisbursementPaidEvent(
            payment.getId(), payment.getReference(), scheme.getId(), scheme.getCode(), scheme.getDepartment(),
            fiscalYear, payment.getBeneficiary().getId(), payment.getBeneficiary().getCitizenId(),
            payment.getAmount(), paidAt);
        try {
            outbox.save(new DisbursementOutbox(payment.getId(), scheme.getDepartment(),
                objectMapper.writeValueAsString(event)));
            domainEvents.enqueueOnce("welfare-disbursed:" + payment.getId(),
                "welfare-disbursed", String.valueOf(payment.getId()), event);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize the paid disbursement event.", exception);
        }
        return toResponse(payment);
    }

    @Transactional
    public DisbursementResponse fail(Long id, String reason) {
        Disbursement payment = disbursements.findByIdForUpdate(id)
            .orElseThrow(() -> new EntityNotFoundException("Disbursement not found: " + id));
        schemes.findByIdForUpdate(payment.getScheme().getId())
            .orElseThrow(() -> new EntityNotFoundException("Welfare scheme not found: " + payment.getScheme().getId()));
        if (payment.getStatus() != DisbursementStatus.PENDING) {
            throw new IllegalStateException("Only pending disbursements can be marked failed.");
        }
        payment.setStatus(DisbursementStatus.FAILED);
        payment.setFailureReason(reason.trim());
        audit.record("FAILED", "Disbursement", id, reason.trim());
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<DisbursementResponse> list() {
        return disbursements.findAllByOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    private ComplianceResponse compliance(Beneficiary beneficiary, WelfareScheme scheme, String periodText) {
        List<String> violations = new ArrayList<>();
        if (beneficiary.getStatus() != BeneficiaryStatus.ACTIVE) {
            violations.add("Beneficiary must be ACTIVE.");
        }
        if (scheme.getStatus() != com.civicpulse.welfare.WelfareTypes.SchemeStatus.ACTIVE) {
            violations.add("Scheme must be ACTIVE.");
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(scheme.getStartDate()) || today.isAfter(scheme.getEndDate())) {
            violations.add("Current date is outside the scheme dates.");
        }
        YearMonth paymentPeriod = YearMonth.parse(periodText);
        if (paymentPeriod.isAfter(YearMonth.now())) violations.add("Payment period cannot be in the future.");
        if (disbursements.existsByBeneficiary_IdAndPaymentPeriodAndStatusIn(
            beneficiary.getId(), periodText, List.of(DisbursementStatus.PENDING, DisbursementStatus.PAID))) {
            violations.add("A non-failed payment already exists for this beneficiary and period.");
        }
        BigDecimal usedOrReserved = disbursements.sumAmountsBySchemeAndStatuses(
            scheme.getId(), List.of(DisbursementStatus.PAID, DisbursementStatus.PENDING));
        BigDecimal remaining = scheme.getAllocatedBudget().subtract(usedOrReserved);
        if (remaining.compareTo(scheme.getBenefitAmount()) < 0) {
            violations.add("Remaining scheme allocation is insufficient for one benefit amount.");
        }
        return new ComplianceResponse(violations.isEmpty(), List.copyOf(violations), beneficiary.getId(),
            scheme.getId(), periodText, scheme.getBenefitAmount(), remaining);
    }

    private Beneficiary findBeneficiary(Long id) {
        return beneficiaries.findById(id).orElseThrow(() -> new EntityNotFoundException("Beneficiary not found: " + id));
    }

    private void validateApprovalStillCompliant(Disbursement payment, WelfareScheme scheme) {
        if (payment.getBeneficiary().getStatus() != BeneficiaryStatus.ACTIVE) {
            throw new IllegalStateException("Beneficiary must remain ACTIVE when the payment is approved.");
        }
        if (scheme.getStatus() != com.civicpulse.welfare.WelfareTypes.SchemeStatus.ACTIVE) {
            throw new IllegalStateException("Scheme must remain ACTIVE when the payment is approved.");
        }
        LocalDate today = LocalDate.now();
        if (today.isBefore(scheme.getStartDate()) || today.isAfter(scheme.getEndDate())) {
            throw new IllegalStateException("Scheme is outside its active date range.");
        }
        if (YearMonth.parse(payment.getPaymentPeriod()).isAfter(YearMonth.now())) {
            throw new IllegalStateException("Payment period cannot be in the future.");
        }
        BigDecimal reservedAndPaid = disbursements.sumAmountsBySchemeAndStatuses(
            scheme.getId(), List.of(DisbursementStatus.PAID, DisbursementStatus.PENDING));
        if (reservedAndPaid.compareTo(scheme.getAllocatedBudget()) > 0) {
            throw new IllegalStateException("Scheme allocation is no longer sufficient to approve this disbursement.");
        }
    }

    private String currentActor() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || !authentication.isAuthenticated() ? "system" : authentication.getName();
    }

    private DisbursementResponse toResponse(Disbursement payment) {
        return new DisbursementResponse(payment.getId(), payment.getBeneficiary().getId(),
            payment.getScheme().getId(), payment.getScheme().getCode(), payment.getScheme().getDepartment(),
            payment.getBeneficiary().getCitizenId(), payment.getAmount(), payment.getPaymentPeriod(),
            payment.getStatus(), payment.getReference(), payment.getCreatedBy(), payment.getApprovedBy(),
            payment.getCreatedAt(), payment.getPaidAt(), payment.getFailureReason());
    }
}
