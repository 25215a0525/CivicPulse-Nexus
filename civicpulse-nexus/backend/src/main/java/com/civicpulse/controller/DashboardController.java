package com.civicpulse.controller;

import com.civicpulse.service.MunicipalApplicationService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final MunicipalApplicationService applications;
    public DashboardController(MunicipalApplicationService applications) { this.applications = applications; }
    @GetMapping("/summary") public Map<String,Object> summary() { return applications.summary(); }
}
