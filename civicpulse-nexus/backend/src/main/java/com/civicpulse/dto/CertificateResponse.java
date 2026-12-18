package com.civicpulse.dto;

import com.civicpulse.entity.Certificate;
import java.time.LocalDate;

public record CertificateResponse(Long id, String applicationId, String certificateNumber, String certificateType,
                                  String applicantName, String childName, LocalDate childDateOfBirth,
                                  LocalDate issueDate, LocalDate expiryDate, String issuingAuthority,
                                  String digitalSignature, String signatureAlgorithm, String signingKeyId, String verificationCode) {
    public static CertificateResponse from(Certificate c) {
        var a = c.getApplication();
        return new CertificateResponse(c.getId(), a.getId(), c.getCertificateNumber(), c.getCertificateType(),
            a.getApplicantName(), a.getChildName(), a.getChildDateOfBirth(), c.getIssueDate(), c.getExpiryDate(),
            c.getIssuingAuthority(), c.getDigitalSignature(), c.getSignatureAlgorithm(), c.getSigningKeyId(), c.getVerificationCode());
    }
}
