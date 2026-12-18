package com.civicpulse.welfare.entity;

import com.civicpulse.welfare.WelfareTypes.DisbursementStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "disbursement",
    uniqueConstraints = @UniqueConstraint(name = "uk_disbursement_reference", columnNames = "reference"),
    indexes = {
        @Index(name = "idx_disbursement_scheme_status", columnList = "scheme_id,status"),
        @Index(name = "idx_disbursement_beneficiary_period", columnList = "beneficiary_id,payment_period")
    })
public class Disbursement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "beneficiary_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_disbursement_beneficiary"))
    private Beneficiary beneficiary;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheme_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_disbursement_scheme"))
    private WelfareScheme scheme;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_period", nullable = false, length = 7)
    private String paymentPeriod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DisbursementStatus status;

    @Column(length = 80, unique = true)
    private String reference;

    @Column(name = "created_by", nullable = false, length = 160)
    private String createdBy;

    @Column(name = "approved_by", length = 160)
    private String approvedBy;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime paidAt;

    @Column(length = 1000)
    private String failureReason;

    protected Disbursement() {}

    public Disbursement(Beneficiary beneficiary, WelfareScheme scheme, BigDecimal amount,
                        String paymentPeriod, String createdBy) {
        this.beneficiary = beneficiary;
        this.scheme = scheme;
        this.amount = amount;
        this.paymentPeriod = paymentPeriod;
        this.createdBy = createdBy;
        this.status = DisbursementStatus.PENDING;
    }
    public Long getId() { return id; }
    public Beneficiary getBeneficiary() { return beneficiary; }
    public WelfareScheme getScheme() { return scheme; }
    public BigDecimal getAmount() { return amount; }
    public String getPaymentPeriod() { return paymentPeriod; }
    public DisbursementStatus getStatus() { return status; }
    public void setStatus(DisbursementStatus status) { this.status = status; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getCreatedBy() { return createdBy; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
}
