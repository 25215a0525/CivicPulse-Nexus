package com.civicpulse.controller;

import com.civicpulse.dto.PermitRequest;
import com.civicpulse.dto.PermitResponse;
import com.civicpulse.service.PermitServiceManager;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/permits")
public class PermitController {
    private final PermitServiceManager service;
    public PermitController(PermitServiceManager service) { this.service = service; }
    @GetMapping public List<PermitResponse> list() { return service.list(); }
    @PostMapping public PermitResponse create(@Valid @RequestBody PermitRequest request) { return service.create(request); }
    @PostMapping("/{id}/approve") public PermitResponse approve(@PathVariable Long id) { return service.approve(id); }
    @PutMapping("/{id}/renew") public PermitResponse renew(@PathVariable Long id) { return service.renew(id); }
}
