package com.civicpulse.welfare.entity;

import com.civicpulse.entity.Citizen;
import com.civicpulse.welfare.WelfareTypes.BeneficiaryStatus;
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
@Table(name = "beneficiary",
    uniqueConstraints = @UniqueConstraint(name = "uk_beneficiary_scheme_citizen",
        columnNames = {"scheme_id", "citizen_id"}),
    indexes = {
        @Index(name = "idx_beneficiary_scheme_status", columnList = "scheme_id,status"),
        @Index(name = "idx_beneficiary_citizen", columnList = "citizen_id")
    })
public class Beneficiary {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scheme_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_beneficiary_scheme"))
    private WelfareScheme scheme;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "citizen_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_beneficiary_citizen"))
    private Citizen citizen;

    @Column(nullable = false, length = 120)
    private String citizenName;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal declaredIncome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BeneficiaryStatus status;

    @Column(length = 2000)
    private String rejectionReason;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime enrolledAt;

    public Beneficiary() {}

    public Long getId() { return id; }
    public WelfareScheme getScheme() { return scheme; }
    public void setScheme(WelfareScheme scheme) { this.scheme = scheme; }
    public Citizen getCitizen() { return citizen; }
    public void setCitizen(Citizen citizen) { this.citizen = citizen; }
    public String getCitizenId() { return citizen == null ? null : citizen.getId(); }
    public Long getSchemeId() { return scheme == null ? null : scheme.getId(); }
    public String getCitizenName() { return citizenName; }
    public void setCitizenName(String citizenName) { this.citizenName = citizenName; }
    public BigDecimal getDeclaredIncome() { return declaredIncome; }
    public void setDeclaredIncome(BigDecimal declaredIncome) { this.declaredIncome = declaredIncome; }
    public BeneficiaryStatus getStatus() { return status; }
    public void setStatus(BeneficiaryStatus status) { this.status = status; }
    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public LocalDateTime getEnrolledAt() { return enrolledAt; }
}
