package com.civicpulse.repository;

import com.civicpulse.entity.Citizen;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitizenRepository extends JpaRepository<Citizen, String> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhoneNumber(String phoneNumber);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, String id);
    boolean existsByPhoneNumberAndIdNot(String phoneNumber, String id);
}
