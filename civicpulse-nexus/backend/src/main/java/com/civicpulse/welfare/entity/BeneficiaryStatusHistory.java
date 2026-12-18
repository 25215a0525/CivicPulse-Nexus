package com.civicpulse.welfare.entity;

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
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "beneficiary_status_history",
    indexes = @Index(name = "idx_beneficiary_history_beneficiary", columnList = "beneficiary_id,created_at"))
public class BeneficiaryStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "beneficiary_id", nullable = false,
        foreignKey = @ForeignKey(name = "fk_beneficiary_history_beneficiary"))
    private Beneficiary beneficiary;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private BeneficiaryStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private BeneficiaryStatus newStatus;

    @Column(nullable = false, length = 160)
    private String actor;

    @Column(length = 2000)
    private String details;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected BeneficiaryStatusHistory() {}

    public BeneficiaryStatusHistory(Beneficiary beneficiary, BeneficiaryStatus previousStatus,
                                    BeneficiaryStatus newStatus, String actor, String details) {
        this.beneficiary = beneficiary;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.actor = actor;
        this.details = details;
    }
    public Long getId() { return id; }
    public Beneficiary getBeneficiary() { return beneficiary; }
    public BeneficiaryStatus getPreviousStatus() { return previousStatus; }
    public BeneficiaryStatus getNewStatus() { return newStatus; }
    public String getActor() { return actor; }
    public String getDetails() { return details; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
