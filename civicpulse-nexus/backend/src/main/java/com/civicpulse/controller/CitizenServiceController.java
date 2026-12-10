package com.civicpulse.controller;

import com.civicpulse.dto.CitizenServiceResponse;
import com.civicpulse.service.ServiceApplicationManager;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/services")
public class CitizenServiceController {
    private final ServiceApplicationManager service;
    public CitizenServiceController(ServiceApplicationManager service) { this.service = service; }
    @GetMapping public List<CitizenServiceResponse> list() { return service.listServices(); }
}
