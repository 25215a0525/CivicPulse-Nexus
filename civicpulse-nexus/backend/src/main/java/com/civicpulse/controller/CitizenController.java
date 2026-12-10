package com.civicpulse.controller;

import com.civicpulse.dto.CitizenRequest;
import com.civicpulse.dto.CitizenResponse;
import com.civicpulse.service.CitizenServiceManager;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/citizens")
public class CitizenController {
    private final CitizenServiceManager service;
    public CitizenController(CitizenServiceManager service) { this.service = service; }
    @PostMapping public ResponseEntity<CitizenResponse> create(@Valid @RequestBody CitizenRequest request) {
        CitizenResponse citizen = service.create(request);
        return ResponseEntity.created(URI.create("/api/citizens/" + citizen.id())).body(citizen);
    }
    @GetMapping public List<CitizenResponse> list() { return service.list(); }
    @GetMapping("/{id}") public CitizenResponse get(@PathVariable String id) { return service.get(id); }
    @PutMapping("/{id}") public CitizenResponse update(@PathVariable String id, @Valid @RequestBody CitizenRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable String id) { service.delete(id); return ResponseEntity.noContent().build(); }
}
