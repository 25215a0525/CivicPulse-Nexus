package com.civicpulse.repository;

import com.civicpulse.entity.CitizenService;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CitizenServiceRepository extends JpaRepository<CitizenService, Long> {
    Optional<CitizenService> findByName(String name);
    List<CitizenService> findAllByOrderByNameAsc();
}
