package com.civicpulse.repository;

import com.civicpulse.entity.CertificateDownloadAudit;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateDownloadAuditRepository extends JpaRepository<CertificateDownloadAudit, Long> {
    List<CertificateDownloadAudit> findByCertificateIdOrderByDownloadedAtDesc(Long certificateId);
}