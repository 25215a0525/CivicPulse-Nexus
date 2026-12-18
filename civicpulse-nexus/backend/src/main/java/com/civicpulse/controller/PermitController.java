package com.civicpulse.controller;

import com.civicpulse.dto.PermitRequest;
import com.civicpulse.dto.PermitResponse;
import com.civicpulse.service.PermitServiceManager;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/permits")
public class PermitController {
    private final PermitServiceManager service;
    public PermitController(PermitServiceManager service) { this.service = service; }
    @GetMapping public List<PermitResponse> list() { return service.list(); }
    @PostMapping
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','COMMISSIONER','ADMIN')")
    public PermitResponse create(@Valid @RequestBody PermitRequest request) { return service.create(request); }
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('COMMISSIONER','ADMIN')")
    public PermitResponse approve(@PathVariable Long id) { return service.approve(id); }
    @PutMapping("/{id}/renew")
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','COMMISSIONER','ADMIN')")
    public PermitResponse renew(@PathVariable Long id) { return service.renew(id); }
}
