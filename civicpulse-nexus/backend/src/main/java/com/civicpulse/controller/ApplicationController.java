package com.civicpulse.controller;

import com.civicpulse.dto.*;
import com.civicpulse.service.MunicipalApplicationService;
import com.civicpulse.repository.ApprovalRepository;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {
    private final MunicipalApplicationService service;
    private final ApprovalRepository approvals;
    public ApplicationController(MunicipalApplicationService service, ApprovalRepository approvals) { this.service = service; this.approvals = approvals; }
    @PostMapping
    @PreAuthorize("hasAnyRole('CITIZEN','OFFICER','COMMISSIONER','ADMIN')")
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/applications/" + result.id())).body(result);
    }
    @GetMapping public List<ApplicationResponse> list() { return service.list(); }
    @GetMapping("/{id}") public ApplicationResponse get(@PathVariable String id) { return service.get(id); }
    @PutMapping("/{id}") public ApplicationResponse update(@PathVariable String id, @Valid @RequestBody ApplicationRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) { service.delete(id); return ResponseEntity.noContent().build(); }
    @GetMapping("/{id}/workflow") public List<WorkflowResponse> workflow(@PathVariable String id) { return service.workflow(id); }
    @GetMapping("/{id}/approval-history") public List<ApprovalResponse> approvals(@PathVariable String id) {
        return approvals.findByApplicationIdOrderByCreatedAtAsc(id).stream().map(ApprovalResponse::from).toList();
    }
}
