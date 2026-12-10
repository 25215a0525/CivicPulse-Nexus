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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {
    private final ApplicationDocumentRepository documents;
    private final MunicipalApplicationRepository applications;
    private static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    public DocumentService(ApplicationDocumentRepository documents, MunicipalApplicationRepository applications) {
        this.documents = documents; this.applications = applications;
    }
    @Transactional(readOnly = true)
    public List<DocumentResponse> list(String applicationId) {
        return documents.findByApplicationIdOrderByIdAsc(applicationId).stream().map(DocumentResponse::from).toList();
    }
    @Transactional
    public DocumentResponse upload(String applicationId, String documentType, MultipartFile file) {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("A document file is required.");
        if (file.getSize() > 5 * 1024 * 1024) throw new IllegalArgumentException("Document size must not exceed 5 MB.");
        if (!ALLOWED_TYPES.contains(file.getContentType()))
            throw new IllegalArgumentException("Only PDF, JPEG and PNG documents are allowed.");
        var application = applications.findById(applicationId).orElseThrow(() -> new EntityNotFoundException("Application not found: " + applicationId));
        ApplicationDocument document = new ApplicationDocument();
        document.setApplication(application); document.setDocumentType(documentType); document.setFileName(file.getOriginalFilename());
        document.setContentType(file.getContentType()); document.setFileSize(file.getSize());
        document.setStatus("Uploaded"); document.setUploadedAt(LocalDateTime.now());
        return DocumentResponse.from(documents.save(document));
    }
    @Transactional
    public DocumentResponse verify(Long id) {
        ApplicationDocument document = documents.findById(id).orElseThrow(() -> new EntityNotFoundException("Document not found: " + id));
        document.setStatus("Verified"); document.setRejectionReason(null); document.setVerifiedAt(LocalDateTime.now());
        return DocumentResponse.from(documents.save(document));
    }
    @Transactional
    public DocumentResponse reject(Long id, DocumentStatusRequest request) {
        ApplicationDocument document = documents.findById(id).orElseThrow(() -> new EntityNotFoundException("Document not found: " + id));
        document.setStatus("Rejected"); document.setRejectionReason(request.reason()); document.setVerifiedAt(null);
        return DocumentResponse.from(documents.save(document));
    }
}
