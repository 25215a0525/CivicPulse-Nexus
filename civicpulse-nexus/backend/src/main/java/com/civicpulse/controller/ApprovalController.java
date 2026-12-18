package com.civicpulse.controller;

import com.civicpulse.dto.ApplicationResponse;
import com.civicpulse.dto.DecisionRequest;
import com.civicpulse.service.MunicipalApplicationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {
    private final MunicipalApplicationService service;
    public ApprovalController(MunicipalApplicationService service) { this.service = service; }
    @GetMapping("/pending") public List<ApplicationResponse> pending() { return service.pending(); }
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('COMMISSIONER','ADMIN')")
    public ApplicationResponse approve(@PathVariable String id, @Valid @RequestBody DecisionRequest request) { return service.approve(id, request); }
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('COMMISSIONER','ADMIN')")
    public ApplicationResponse reject(@PathVariable String id, @Valid @RequestBody DecisionRequest request) { return service.reject(id, request); }
}
