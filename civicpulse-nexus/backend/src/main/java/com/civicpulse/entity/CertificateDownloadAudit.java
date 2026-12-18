package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "certificate_download_audit")
public class CertificateDownloadAudit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "certificate_id")
    private Certificate certificate;
    @Column(length = 100)
    private String actor;
    @Column(nullable = false)
    private LocalDateTime downloadedAt;

    public CertificateDownloadAudit() {}
    public CertificateDownloadAudit(Certificate certificate, String actor) {
        this.certificate = certificate;
        this.actor = actor;
        this.downloadedAt = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public Certificate getCertificate() { return certificate; }
    public String getActor() { return actor; }
    public LocalDateTime getDownloadedAt() { return downloadedAt; }
}