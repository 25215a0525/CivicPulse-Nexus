package com.civicpulse.repository;

import com.civicpulse.entity.Permit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermitRepository extends JpaRepository<Permit, Long> {}
