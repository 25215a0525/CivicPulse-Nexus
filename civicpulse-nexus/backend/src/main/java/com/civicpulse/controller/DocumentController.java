package com.civicpulse.controller;

import com.civicpulse.dto.DocumentResponse;
import com.civicpulse.dto.DocumentStatusRequest;
import com.civicpulse.service.DocumentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
    private final DocumentService service;
    public DocumentController(DocumentService service) { this.service = service; }
    @GetMapping public List<DocumentResponse> list(@RequestParam String applicationId) { return service.list(applicationId); }
    @PostMapping(value="/upload", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public DocumentResponse upload(@RequestParam String applicationId, @RequestParam String documentType, @RequestParam("file") MultipartFile file) {
        return service.upload(applicationId, documentType, file);
    }
    @PutMapping("/{id}/verify") public DocumentResponse verify(@PathVariable Long id) { return service.verify(id); }
    @PutMapping("/{id}/reject") public DocumentResponse reject(@PathVariable Long id, @Valid @RequestBody DocumentStatusRequest request) { return service.reject(id, request); }
}
