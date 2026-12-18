package com.civicpulse.controller;

import com.civicpulse.dto.LicenseRequest;
import com.civicpulse.dto.LicenseResponse;
import com.civicpulse.service.LicenseServiceManager;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/licenses")
public class LicenseController {
    private final LicenseServiceManager service;
    public LicenseController(LicenseServiceManager service) { this.service = service; }
    @GetMapping public List<LicenseResponse> list() { return service.list(); }
    @PostMapping
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','COMMISSIONER','ADMIN')")
    public LicenseResponse create(@Valid @RequestBody LicenseRequest request) { return service.create(request); }
    @PutMapping("/{id}/renew")
    @PreAuthorize("hasAnyRole('OFFICER','COMMISSIONER','ADMIN')")
    public LicenseResponse renew(@PathVariable Long id) { return service.renew(id); }
}
