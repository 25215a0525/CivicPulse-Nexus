package com.civicpulse.controller;

import com.civicpulse.dto.*;
import com.civicpulse.service.GrievanceServiceManager;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/grievances")
public class GrievanceController {
    private final GrievanceServiceManager service;
    public GrievanceController(GrievanceServiceManager service) { this.service = service; }
    @PostMapping public ResponseEntity<GrievanceResponse> create(@Valid @RequestBody GrievanceRequest request) {
        GrievanceResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/grievances/" + result.id())).body(result);
    }
    @GetMapping public List<GrievanceResponse> list() { return service.list(); }
    @GetMapping("/search")
    public Page<GrievanceResponse> search(@RequestParam(required = false) String query,
                                          @RequestParam(required = false) String category,
                                          @RequestParam(required = false) String severity,
                                          @RequestParam(required = false) String status,
                                          @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        return service.search(query, category, severity, status, pageable);
    }
    @GetMapping("/{id}") public GrievanceResponse get(@PathVariable String id) { return service.get(id); }
    @PutMapping("/{id}") public GrievanceResponse update(@PathVariable String id, @Valid @RequestBody GrievanceRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) { service.delete(id); return ResponseEntity.noContent().build(); }
    @GetMapping("/{id}/history") public List<HistoryResponse> history(@PathVariable String id) { return service.history(id); }
    @PostMapping("/{id}/escalate") public GrievanceResponse escalate(@PathVariable String id, @Valid @RequestBody EscalateRequest request) { return service.escalate(id, request); }
}
