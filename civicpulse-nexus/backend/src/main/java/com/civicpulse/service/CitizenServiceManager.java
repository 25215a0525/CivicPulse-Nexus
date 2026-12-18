package com.civicpulse.service;

import com.civicpulse.dto.CitizenRequest;
import com.civicpulse.dto.CitizenResponse;
import com.civicpulse.entity.Citizen;
import com.civicpulse.repository.CitizenRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CitizenServiceManager {
    private final CitizenRepository repository;
    public CitizenServiceManager(CitizenRepository repository) { this.repository = repository; }

    @Transactional
    public CitizenResponse create(CitizenRequest request) {
        String email = normalizeEmail(request.email());
        String phone = normalizePhone(request.phoneNumber());
        if (repository.existsByEmailIgnoreCase(email)) throw new IllegalArgumentException("A citizen with this email already exists.");
        if (repository.existsByPhoneNumber(phone)) throw new IllegalArgumentException("A citizen with this phone number already exists.");
        Citizen citizen = new Citizen(IdGenerator.create("CTZ"), request.fullName(), request.dateOfBirth(),
            request.gender(), phone, email, request.address(), request.wardNumber(), false);
        return CitizenResponse.from(repository.save(citizen));
    }
    @Transactional(readOnly = true)
    public List<CitizenResponse> list() { return repository.findAll().stream().map(CitizenResponse::from).toList(); }
    @Transactional(readOnly = true)
    public CitizenResponse get(String id) { return CitizenResponse.from(find(id)); }
    @Transactional
    public CitizenResponse update(String id, CitizenRequest request) {
        Citizen citizen = find(id);
        String email = normalizeEmail(request.email());
        String phone = normalizePhone(request.phoneNumber());
        if (repository.existsByEmailIgnoreCaseAndIdNot(email, id)) throw new IllegalArgumentException("A citizen with this email already exists.");
        if (repository.existsByPhoneNumberAndIdNot(phone, id)) throw new IllegalArgumentException("A citizen with this phone number already exists.");
        citizen.setFullName(request.fullName()); citizen.setDateOfBirth(request.dateOfBirth()); citizen.setGender(request.gender());
        citizen.setPhoneNumber(phone); citizen.setEmail(email); citizen.setAddress(request.address());
        citizen.setWardNumber(request.wardNumber());
        return CitizenResponse.from(repository.save(citizen));
    }
    @Transactional
    public void delete(String id) {
        Citizen citizen = find(id);
        try { repository.delete(citizen); repository.flush(); }
        catch (DataIntegrityViolationException ex) { throw new DataIntegrityViolationException("This citizen has linked grievances or service applications and cannot be deleted.", ex); }
    }
    private Citizen find(String id) { return repository.findById(id).orElseThrow(() -> new EntityNotFoundException("Citizen not found: " + id)); }
    private String normalizeEmail(String email) { return email == null ? "" : email.trim().toLowerCase(); }
    private String normalizePhone(String phone) { return phone == null ? "" : phone.trim().replaceAll("[^0-9+]", ""); }
}
