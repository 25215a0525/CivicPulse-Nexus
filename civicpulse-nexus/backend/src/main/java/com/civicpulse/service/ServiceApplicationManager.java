package com.civicpulse.service;

import com.civicpulse.dto.ServiceApplicationRequest;
import com.civicpulse.dto.ServiceApplicationResponse;
import com.civicpulse.dto.CitizenServiceResponse;
import com.civicpulse.entity.Citizen;
import com.civicpulse.entity.CitizenService;
import com.civicpulse.entity.ServiceApplication;
import com.civicpulse.repository.CitizenRepository;
import com.civicpulse.repository.CitizenServiceRepository;
import com.civicpulse.repository.ServiceApplicationRepository;
import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ServiceApplicationManager {
    private final ServiceApplicationRepository applications;
    private final CitizenRepository citizens;
    private final CitizenServiceRepository services;
    public ServiceApplicationManager(ServiceApplicationRepository applications, CitizenRepository citizens, CitizenServiceRepository services) {
        this.applications = applications; this.citizens = citizens; this.services = services;
    }
    @Transactional(readOnly = true)
    public List<CitizenServiceResponse> listServices() {
        return services.findAllByOrderByNameAsc().stream().map(CitizenServiceResponse::from).toList();
    }
    @Transactional
    public ServiceApplicationResponse create(ServiceApplicationRequest request) {
        ServiceApplication app = new ServiceApplication();
        app.setId(IdGenerator.create("APP"));
        app.setCitizen(citizens.findById(request.citizenId()).orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + request.citizenId())));
        app.setService(services.findByName(request.serviceName()).orElseThrow(() -> new EntityNotFoundException("Service not found: " + request.serviceName())));
        app.setStatus(request.status() == null || request.status().isBlank() ? "Submitted" : request.status());
        app.setNotes(request.notes());
        app.setCreatedAt(LocalDateTime.now()); app.setUpdatedAt(app.getCreatedAt());
        return ServiceApplicationResponse.from(applications.save(app));
    }
    @Transactional(readOnly = true)
    public List<ServiceApplicationResponse> list() { return applications.findAll().stream().map(ServiceApplicationResponse::from).toList(); }
    @Transactional
    public ServiceApplicationResponse update(String id, ServiceApplicationRequest request) {
        ServiceApplication app = applications.findById(id).orElseThrow(() -> new EntityNotFoundException("Service application not found: " + id));
        if (request.citizenId() != null && !request.citizenId().isBlank()) {
            Citizen citizen = citizens.findById(request.citizenId()).orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + request.citizenId()));
            app.setCitizen(citizen);
        }
        if (request.serviceName() != null && !request.serviceName().isBlank()) {
            CitizenService service = services.findByName(request.serviceName()).orElseThrow(() -> new EntityNotFoundException("Service not found: " + request.serviceName()));
            app.setService(service);
        }
        if (request.status() != null && !request.status().isBlank()) app.setStatus(request.status());
        app.setNotes(request.notes()); app.setUpdatedAt(LocalDateTime.now());
        return ServiceApplicationResponse.from(app);
    }
}
