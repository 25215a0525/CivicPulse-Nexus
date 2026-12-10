package com.civicpulse.repository;

import com.civicpulse.entity.MunicipalApplication;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MunicipalApplicationRepository extends JpaRepository<MunicipalApplication, String> {
    List<MunicipalApplication> findByStatusIn(List<String> statuses);
}
