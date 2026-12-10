package com.civicpulse.controller;

import com.civicpulse.dto.EscalationResponse;
import com.civicpulse.service.GrievanceServiceManager;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/escalations")
public class EscalationController {
    private final GrievanceServiceManager service;
    public EscalationController(GrievanceServiceManager service) { this.service = service; }
    @GetMapping public List<EscalationResponse> list() { return service.listEscalations(); }
}
