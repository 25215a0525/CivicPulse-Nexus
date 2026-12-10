package com.civicpulse.controller;

import com.civicpulse.dto.GrievanceResponse;
import com.civicpulse.service.GrievanceServiceManager;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sla")
public class SlaController {
    private final GrievanceServiceManager service;
    public SlaController(GrievanceServiceManager service) { this.service = service; }
    @GetMapping("/summary") public Map<String, Object> summary() { return service.summary(); }
    @GetMapping("/overdue") public List<GrievanceResponse> overdue() { return service.overdue(); }
    @GetMapping("/performance") public List<Map<String, Object>> performance() { return service.performance(); }
}
