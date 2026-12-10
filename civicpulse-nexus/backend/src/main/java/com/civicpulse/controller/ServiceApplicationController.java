package com.civicpulse.controller;

import com.civicpulse.dto.ServiceApplicationRequest;
import com.civicpulse.dto.ServiceApplicationResponse;
import com.civicpulse.service.ServiceApplicationManager;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/services/applications")
public class ServiceApplicationController {
    private final ServiceApplicationManager service;
    public ServiceApplicationController(ServiceApplicationManager service) { this.service = service; }
    @PostMapping public ResponseEntity<ServiceApplicationResponse> create(@Valid @RequestBody ServiceApplicationRequest request) {
        ServiceApplicationResponse result = service.create(request);
        return ResponseEntity.created(URI.create("/api/services/applications/" + result.id())).body(result);
    }
    @GetMapping public List<ServiceApplicationResponse> list() { return service.list(); }
    @PutMapping("/{id}") public ServiceApplicationResponse update(@PathVariable String id, @Valid @RequestBody ServiceApplicationRequest request) { return service.update(id, request); }
}
