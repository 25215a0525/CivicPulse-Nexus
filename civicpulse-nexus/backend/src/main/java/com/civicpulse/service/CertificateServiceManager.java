package com.civicpulse.service;

import com.civicpulse.dto.CertificateResponse;
import com.civicpulse.entity.*;
import com.civicpulse.repository.*;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.persistence.EntityNotFoundException;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CertificateServiceManager {
    private final CertificateRepository certificates;
    private final MunicipalApplicationRepository applications;
    private final ApplicationDocumentRepository documents;

    public CertificateServiceManager(CertificateRepository certificates, MunicipalApplicationRepository applications,
                                     ApplicationDocumentRepository documents) {
        this.certificates = certificates; this.applications = applications; this.documents = documents;
    }
    @Transactional(readOnly = true)
    public List<CertificateResponse> list() { return certificates.findAll().stream().map(CertificateResponse::from).toList(); }
    @Transactional(readOnly = true)
    public CertificateResponse verify(String number) {
        return CertificateResponse.from(certificates.findByCertificateNumber(number).orElseThrow(() -> new EntityNotFoundException("Certificate not found: " + number)));
    }
    @Transactional
    public CertificateResponse generate(String applicationId) {
        var existing = certificates.findByApplicationId(applicationId);
        if (existing.isPresent()) return CertificateResponse.from(existing.get());
        MunicipalApplication app = applications.findById(applicationId).orElseThrow(() -> new EntityNotFoundException("Application not found: " + applicationId));
        if (!"Approved".equals(app.getStatus())) throw new IllegalStateException("Only approved applications can generate certificates.");
        var required = documents.findByApplicationIdOrderByIdAsc(applicationId);
        boolean valid = !required.isEmpty() && required.stream().allMatch(d -> "Verified".equals(d.getStatus()));
        if (!valid) throw new IllegalStateException("All mandatory documents must be verified before certificate generation.");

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
        certificate.setDigitalSignature("Digitally signed by Municipal Admin");
        certificate.setVerificationCode("CPN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        app.setStatus("Completed"); app.setWorkflowStage("Certificate/Permit Generation");
        certificates.save(certificate);
        applications.save(app);
        return CertificateResponse.from(certificate);
    }
    @Transactional(readOnly = true)
    public byte[] download(Long id) {
        Certificate certificate = certificates.findById(id).orElseThrow(() -> new EntityNotFoundException("Certificate not found: " + id));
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
}
