package com.civicpulse.repository;

import com.civicpulse.entity.ServiceApplication;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceApplicationRepository extends JpaRepository<ServiceApplication, String> {}
