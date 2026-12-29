package com.civicpulse.service;

import com.civicpulse.dto.CertificateResponse;
import com.civicpulse.entity.*;
import com.civicpulse.repository.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.persistence.EntityNotFoundException;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.security.KeyPair;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.security.KeyFactory;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class CertificateServiceManager {
    private final CertificateRepository certificates;
    private final MunicipalApplicationRepository applications;
    private final ApplicationDocumentRepository documents;
    private final CertificateSigningKeyProvider signingKeys;
    private final CertificateDownloadAuditRepository downloadAudit;
    private final DomainEventOutboxWriter domainEvents;

    public CertificateServiceManager(CertificateRepository certificates, MunicipalApplicationRepository applications,
                                     ApplicationDocumentRepository documents, CertificateDownloadAuditRepository downloadAudit,
                                     CertificateSigningKeyProvider signingKeys, DomainEventOutboxWriter domainEvents) {
        this.certificates = certificates; this.applications = applications; this.documents = documents;
        this.downloadAudit = downloadAudit;
        this.signingKeys = signingKeys; this.domainEvents = domainEvents;
    }
    @Transactional(readOnly = true)
    public List<CertificateResponse> list() { return certificates.findAll().stream().map(CertificateResponse::from).toList(); }
    @Transactional(readOnly = true)
    public List<java.util.Map<String, Object>> downloadHistory(Long certificateId) {
        certificates.findById(certificateId).orElseThrow(() -> new EntityNotFoundException("Certificate not found: " + certificateId));
        return downloadAudit.findByCertificateIdOrderByDownloadedAtDesc(certificateId).stream()
            .map(a -> java.util.Map.<String, Object>of("id", a.getId(), "actor", a.getActor(), "downloadedAt", a.getDownloadedAt()))
            .toList();
    }
    @Transactional(readOnly = true)
    public CertificateResponse verify(String number) {
        Certificate certificate = certificates.findByCertificateNumber(number)
            .orElseThrow(() -> new EntityNotFoundException("Certificate not found: " + number));
        if (certificate.getExpiryDate() != null && certificate.getExpiryDate().isBefore(LocalDate.now()))
            throw new IllegalStateException("This certificate has expired.");
        if (!verifySignature(certificate))
            throw new IllegalStateException("The certificate digital signature could not be verified.");
        return CertificateResponse.from(certificate);
    }
    @Transactional
    public CertificateResponse generate(String applicationId) {
        var existing = certificates.findByApplicationId(applicationId);
        if (existing.isPresent()) {
            Certificate certificate = existing.get();
            if (certificate.getPublicKey() == null || certificate.getDigitalSignature() == null) {
                if (certificate.getExpiryDate() == null) certificate.setExpiryDate(LocalDate.now().plusYears(5));
                certificate.setPublicKey(Base64.getEncoder().encodeToString(signingKeys.currentKeyPair().getPublic().getEncoded()));
                certificate.setSigningKeyId(signingKeys.keyId());
                certificate.setSignatureAlgorithm("SHA256withRSA");
                if (certificate.getVerificationCode() == null)
                    certificate.setVerificationCode("CPN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
                certificate.setDigitalSignature(signPayload(certificate));
                certificates.save(certificate);
            }
            return CertificateResponse.from(certificate);
        }
        MunicipalApplication app = applications.findById(applicationId).orElseThrow(() -> new EntityNotFoundException("Application not found: " + applicationId));
        if (!"Approved".equals(app.getStatus())) throw new IllegalStateException("Only approved applications can generate certificates.");
        var required = documents.findByApplicationIdOrderByIdAsc(applicationId);
        boolean valid = !required.isEmpty() && required.stream().allMatch(d -> "Verified".equals(d.getStatus()));
        if (!valid) throw new IllegalStateException("All mandatory documents must be verified before certificate generation.");
        BigDecimal fee = feeFor(app.getService().getName());

        String prefix = switch (app.getService().getName()) {
            case "Birth Certificate" -> "BC";
            case "Death Certificate" -> "DC";
            case "Income Certificate" -> "IC";
            case "Residence Certificate" -> "RC";
            default -> "MC";
        };
        String suffix = applicationId.contains("-") ? applicationId.substring(applicationId.lastIndexOf('-') + 1) : String.format("%04d", UUID.randomUUID().hashCode() & 0xFFFF);
        String number = prefix + "-" + LocalDate.now().getYear() + "-" + suffix;
        Certificate certificate = new Certificate();
        certificate.setApplication(app); certificate.setCertificateNumber(number);
        certificate.setCertificateType(app.getService().getName()); certificate.setIssueDate(LocalDate.now());
        certificate.setIssuingAuthority("Municipal Corporation Administration");
        certificate.setExpiryDate(LocalDate.now().plusYears(5));
        certificate.setPublicKey(Base64.getEncoder().encodeToString(signingKeys.currentKeyPair().getPublic().getEncoded()));
        certificate.setSigningKeyId(signingKeys.keyId());
        certificate.setSignatureAlgorithm("SHA256withRSA");
        certificate.setFee(fee);
        certificate.setVerificationCode("CPN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        certificate.setDigitalSignature(signPayload(certificate));
        app.setStatus("Completed"); app.setWorkflowStage("Certificate/Permit Generation");
        Certificate saved = certificates.save(certificate);
        applications.save(app);
        domainEvents.enqueueOnce("certificate-issued:" + saved.getCertificateNumber(),
            "certificate-issued", saved.getCertificateNumber(),
            saved.getCertificateNumber() + ":" + saved.getFee().setScale(2).toPlainString());
        return CertificateResponse.from(saved);
    }

    private BigDecimal feeFor(String serviceName) {
        return switch (serviceName) {
            case "Birth Certificate", "Death Certificate" -> new BigDecimal("50.00");
            case "Income Certificate", "Residence Certificate" -> new BigDecimal("100.00");
            case "Trade License", "Trade Licence" -> new BigDecimal("1000.00");
            default -> throw new IllegalStateException(
                "No certificate fee schedule is configured for service: " + serviceName);
        };
    }
    @Transactional(readOnly = true)
    public byte[] download(Long id) {
        Certificate certificate = certificates.findById(id).orElseThrow(() -> new EntityNotFoundException("Certificate not found: " + id));
        if (certificate.getExpiryDate() != null && certificate.getExpiryDate().isBefore(LocalDate.now()))
            throw new IllegalStateException("Expired certificates cannot be downloaded.");
        downloadAudit.save(new CertificateDownloadAudit(certificate, actor()));
        MunicipalApplication app = certificate.getApplication();
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, output);
            document.open();
            Paragraph heading = new Paragraph("CIVICPULSE MUNICIPAL CORPORATION");
            heading.setAlignment(Element.ALIGN_CENTER);
            heading.add("\n");
            Paragraph title = new Paragraph(certificate.getCertificateType().toUpperCase());
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(heading); document.add(title); document.add(Chunk.NEWLINE);
            document.add(new Paragraph("Certificate ID: " + certificate.getCertificateNumber()));
            document.add(new Paragraph("Applicant: " + app.getApplicantName()));
            document.add(new Paragraph("Citizen ID: " + app.getCitizen().getId()));
            document.add(new Paragraph("Address: " + app.getAddress()));
            if (app.getChildName() != null) document.add(new Paragraph("Child Name: " + app.getChildName()));
            if (app.getChildDateOfBirth() != null) document.add(new Paragraph("Date of Birth: " + app.getChildDateOfBirth()));
            document.add(new Paragraph("Issue Date: " + certificate.getIssueDate()));
            document.add(new Paragraph("Issuing Authority: " + certificate.getIssuingAuthority()));
            document.add(new Paragraph("Digital Signature: " + certificate.getDigitalSignature()));
            document.add(new Paragraph("Verification Code / QR Reference: " + certificate.getVerificationCode()));
            document.close();
            return output.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not generate certificate PDF.", ex);
        }
    }

    private String signPayload(Certificate certificate) {
        try {
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initSign(signingKeys.currentKeyPair().getPrivate());
            signature.update(certificatePayload(certificate).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not digitally sign the certificate.", ex);
        }
    }

    private boolean verifySignature(Certificate certificate) {
        if (certificate.getDigitalSignature() == null || certificate.getPublicKey() == null) return false;
        try {
            byte[] publicBytes = Base64.getDecoder().decode(certificate.getPublicKey());
            RSAPublicKey publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(publicBytes));
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(publicKey);
            signature.update(certificatePayload(certificate).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode(certificate.getDigitalSignature()));
        } catch (Exception ex) {
            return false;
        }
    }

    private String certificatePayload(Certificate certificate) {
        return String.join("|",
            certificate.getCertificateNumber(),
            String.valueOf(certificate.getIssueDate()),
            String.valueOf(certificate.getExpiryDate()),
            certificate.getCertificateType(),
            certificate.getVerificationCode());
    }

    private String actor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) return "PUBLIC";
        return authentication.getName();
    }
}
