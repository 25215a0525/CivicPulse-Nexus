package com.civicpulse.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "application_documents")
public class ApplicationDocument {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private MunicipalApplication application;
    @Column(nullable = false, length = 100)
    private String documentType;
    @Column(length = 500)
    private String fileName;
    @Column(length = 80)
    private String contentType;
    private Long fileSize;
    @Column(length = 30)
    private String status = "Not Submitted";
    @Column(length = 2000)
    private String rejectionReason;
    private LocalDateTime uploadedAt;
    private LocalDateTime verifiedAt;
    @Column(name = "stored_content", columnDefinition = "bytea")
    private byte[] storedContent;
    @Column(length = 64)
    private String sha256Hash;
    @Column(length = 500)
    private String originalSha256Hash;

    public ApplicationDocument() {}
    public Long getId() { return id; }
    public MunicipalApplication getApplication() { return application; } public void setApplication(MunicipalApplication application) { this.application = application; }
    public String getDocumentType() { return documentType; } public void setDocumentType(String documentType) { this.documentType = documentType; }
    public String getFileName() { return fileName; } public void setFileName(String fileName) { this.fileName = fileName; }
    public String getContentType() { return contentType; } public void setContentType(String contentType) { this.contentType = contentType; }
    public Long getFileSize() { return fileSize; } public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getStatus() { return status; } public void setStatus(String status) { this.status = status; }
    public String getRejectionReason() { return rejectionReason; } public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
    public LocalDateTime getUploadedAt() { return uploadedAt; } public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; } public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
    public byte[] getStoredContent() { return storedContent; }
    public void setStoredContent(byte[] storedContent) { this.storedContent = storedContent; }
    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }
    public String getOriginalSha256Hash() { return originalSha256Hash; }
    public void setOriginalSha256Hash(String originalSha256Hash) { this.originalSha256Hash = originalSha256Hash; }
}
