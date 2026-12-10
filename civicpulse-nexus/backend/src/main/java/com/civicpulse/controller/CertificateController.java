package com.civicpulse.controller;

import com.civicpulse.dto.CertificateResponse;
import com.civicpulse.service.CertificateServiceManager;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/certificates")
public class CertificateController {
    private final CertificateServiceManager service;
    public CertificateController(CertificateServiceManager service) { this.service = service; }
    @GetMapping public List<CertificateResponse> list() { return service.list(); }
    @PostMapping("/generate/{applicationId}") public CertificateResponse generate(@PathVariable String applicationId) { return service.generate(applicationId); }
    @GetMapping("/verify/{certificateNumber}") public CertificateResponse verify(@PathVariable String certificateNumber) { return service.verify(certificateNumber); }
    @GetMapping("/download/{id}")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        byte[] pdf = service.download(id);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=certificate-" + id + ".pdf")
            .contentType(MediaType.APPLICATION_PDF).body(pdf);
    }
}
