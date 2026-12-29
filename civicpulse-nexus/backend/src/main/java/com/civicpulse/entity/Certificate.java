package com.civicpulse.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "certificates", uniqueConstraints = @UniqueConstraint(name = "uk_certificate_number", columnNames = "certificate_number"))
public class Certificate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false)
    @JoinColumn(name = "application_id", unique = true)
    private MunicipalApplication application;
    @Column(name = "certificate_number", nullable = false, length = 32)
    private String certificateNumber;
    @Column(nullable = false, length = 30)
    private String certificateType;
    private LocalDate issueDate;
    @Column(length = 100)
    private String issuingAuthority;
    @Column(length = 500)
    private String digitalSignature;
    @Column(length = 500)
    private String verificationCode;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    private LocalDate expiryDate;
    @Column(length = 4096)
    private String signatureAlgorithm;
    @Column(length = 2048)
    private String publicKey;
    @Column(length = 100)
    private String signingKeyId;
    @Column(name = "certificate_fee", precision = 19, scale = 2)
    private BigDecimal fee;

    public Certificate() {}
    @PrePersist void prePersist() { if (createdAt == null) createdAt = LocalDateTime.now(); }
    public Long getId() { return id; }
    public MunicipalApplication getApplication() { return application; } public void setApplication(MunicipalApplication application) { this.application = application; }
    public String getCertificateNumber() { return certificateNumber; } public void setCertificateNumber(String certificateNumber) { this.certificateNumber = certificateNumber; }
    public String getCertificateType() { return certificateType; } public void setCertificateType(String certificateType) { this.certificateType = certificateType; }
    public LocalDate getIssueDate() { return issueDate; } public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public String getIssuingAuthority() { return issuingAuthority; } public void setIssuingAuthority(String issuingAuthority) { this.issuingAuthority = issuingAuthority; }
    public String getDigitalSignature() { return digitalSignature; } public void setDigitalSignature(String digitalSignature) { this.digitalSignature = digitalSignature; }
    public String getVerificationCode() { return verificationCode; } public void setVerificationCode(String verificationCode) { this.verificationCode = verificationCode; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDate getExpiryDate() { return expiryDate; } public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public String getSignatureAlgorithm() { return signatureAlgorithm; } public void setSignatureAlgorithm(String signatureAlgorithm) { this.signatureAlgorithm = signatureAlgorithm; }
    public String getPublicKey() { return publicKey; } public void setPublicKey(String publicKey) { this.publicKey = publicKey; }
    public String getSigningKeyId() { return signingKeyId; } public void setSigningKeyId(String signingKeyId) { this.signingKeyId = signingKeyId; }
    public BigDecimal getFee() { return fee; } public void setFee(BigDecimal fee) { this.fee = fee; }
}
