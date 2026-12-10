package com.civicpulse.repository;

import com.civicpulse.entity.Grievance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GrievanceRepository extends JpaRepository<Grievance, String> {
    List<Grievance> findByStatusNotIn(List<String> statuses);
}
