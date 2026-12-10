package com.civicpulse.controller;

import com.civicpulse.dto.ApplicationResponse;
import com.civicpulse.dto.DecisionRequest;
import com.civicpulse.service.MunicipalApplicationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {
    private final MunicipalApplicationService service;
    public ApprovalController(MunicipalApplicationService service) { this.service = service; }
    @GetMapping("/pending") public List<ApplicationResponse> pending() { return service.pending(); }
    @PostMapping("/{id}/approve") public ApplicationResponse approve(@PathVariable String id, @RequestBody(required=false) DecisionRequest request) { return service.approve(id, request == null ? new DecisionRequest("") : request); }
    @PostMapping("/{id}/reject") public ApplicationResponse reject(@PathVariable String id, @Valid @RequestBody DecisionRequest request) { return service.reject(id, request); }
}
