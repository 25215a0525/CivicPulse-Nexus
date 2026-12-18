package com.civicpulse.service;

import com.civicpulse.dto.DocumentResponse;
import com.civicpulse.dto.DocumentStatusRequest;
import com.civicpulse.entity.ApplicationDocument;
import com.civicpulse.repository.ApplicationDocumentRepository;
import com.civicpulse.repository.MunicipalApplicationRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.security.MessageDigest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.civicpulse.entity.DocumentStatusHistory;
import com.civicpulse.repository.DocumentStatusHistoryRepository;
import org.springframework.security.core.context.SecurityContextHolder;

@Service
public class DocumentService {
    private final ApplicationDocumentRepository documents;
    private final MunicipalApplicationRepository applications;
    private final DocumentStatusHistoryRepository history;
    private static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    public DocumentService(ApplicationDocumentRepository documents, MunicipalApplicationRepository applications,
                           DocumentStatusHistoryRepository history) {
        this.documents = documents; this.applications = applications; this.history = history;
    }
    @Transactional(readOnly = true)
    public List<DocumentResponse> list(String applicationId) {
        return documents.findByApplicationIdOrderByIdAsc(applicationId).stream().map(DocumentResponse::from).toList();
    }
    @Transactional(readOnly = true)
    public List<java.util.Map<String, Object>> history(Long documentId) {
        documents.findById(documentId).orElseThrow(() -> new EntityNotFoundException("Document not found: " + documentId));
        return history.findByDocumentIdOrderByCreatedAtAsc(documentId).stream()
            .map(h -> java.util.Map.<String, Object>of(
                "id", h.getId(),
                "status", h.getStatus(),
                "reason", h.getReason() == null ? "" : h.getReason(),
                "actor", h.getActor(),
                "createdAt", h.getCreatedAt()))
            .toList();
    }
    @Transactional
    public DocumentResponse upload(String applicationId, String documentType, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("A document file is required.");
        if (file.getSize() > 5 * 1024 * 1024) throw new IllegalArgumentException("Document size must not exceed 5 MB.");
        if (!ALLOWED_TYPES.contains(file.getContentType()))
            throw new IllegalArgumentException("Only PDF, JPEG and PNG documents are allowed.");
        byte[] content;
        try { content = file.getBytes(); } catch (Exception ex) { throw new IllegalStateException("Could not read uploaded document.", ex); }
        validateFileSignature(content, file.getContentType());
        var application = applications.findById(applicationId).orElseThrow(() -> new EntityNotFoundException("Application not found: " + applicationId));
        ApplicationDocument document = new ApplicationDocument();
        document.setApplication(application); document.setDocumentType(documentType); document.setFileName(file.getOriginalFilename());
        document.setContentType(file.getContentType()); document.setFileSize(file.getSize());
        document.setStoredContent(content);
        String hash = hash(content);
        document.setSha256Hash(hash);
        document.setOriginalSha256Hash(hash);
        document.setStatus("Uploaded"); document.setUploadedAt(LocalDateTime.now());
        document = documents.save(document);
        history.save(new DocumentStatusHistory(document, "Uploaded", "Document uploaded.", actor()));
        return DocumentResponse.from(document);
    }
    @Transactional
    public DocumentResponse verify(Long id) {
        ApplicationDocument document = documents.findById(id).orElseThrow(() -> new EntityNotFoundException("Document not found: " + id));
        if (!"Uploaded".equals(document.getStatus()))
            throw new IllegalStateException("Only uploaded documents can be verified.");
        if (document.getStoredContent() == null || !hash(document.getStoredContent()).equals(document.getOriginalSha256Hash()))
            throw new IllegalStateException("Document integrity check failed. The stored document has changed.");
        document.setStatus("Verified"); document.setRejectionReason(null); document.setVerifiedAt(LocalDateTime.now());
        document = documents.save(document);
        history.save(new DocumentStatusHistory(document, "Verified", "Document integrity verified.", actor()));
        return DocumentResponse.from(document);
    }
    @Transactional
    public DocumentResponse reject(Long id, DocumentStatusRequest request) {
        ApplicationDocument document = documents.findById(id).orElseThrow(() -> new EntityNotFoundException("Document not found: " + id));
        if (!"Uploaded".equals(document.getStatus()))
            throw new IllegalStateException("Only uploaded documents can be rejected.");
        document.setStatus("Rejected"); document.setRejectionReason(request.reason()); document.setVerifiedAt(null);
        document = documents.save(document);
        history.save(new DocumentStatusHistory(document, "Rejected", request.reason(), actor()));
        return DocumentResponse.from(document);
    }
    private void validateFileSignature(byte[] content, String contentType) {
        if (content == null || content.length < 4) throw new IllegalArgumentException("The uploaded file is empty or too small.");
        boolean pdf = content[0]=='%' && content[1]=='P' && content[2]=='D' && content[3]=='F';
        boolean jpeg = (content[0]&0xff)==0xff && (content[1]&0xff)==0xd8 && (content[2]&0xff)==0xff;
        boolean png = content.length >= 8 && content[0]==(byte)0x89 && content[1]==0x50 && content[2]==0x4e && content[3]==0x47
            && content[4]==0x0d && content[5]==0x0a && content[6]==0x1a && content[7]==0x0a;
        boolean valid = ("application/pdf".equals(contentType) && pdf)
            || ("image/jpeg".equals(contentType) && jpeg)
            || ("image/png".equals(contentType) && png);
        if (!valid) throw new IllegalArgumentException("The file signature does not match its declared PDF, JPEG or PNG type.");
    }
    private String hash(byte[] content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(content);
            StringBuilder hex = new StringBuilder();
            for (byte value : digest) hex.append(String.format("%02x", value));
            return hex.toString();
        } catch (Exception ex) { throw new IllegalStateException("Could not calculate document hash.", ex); }
    }
    private String actor() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) return "SYSTEM";
        return authentication.getName();
    }
}
