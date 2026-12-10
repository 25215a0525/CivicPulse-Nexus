package com.civicpulse.repository;

import com.civicpulse.entity.WorkflowHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowHistoryRepository extends JpaRepository<WorkflowHistory, Long> {
    List<WorkflowHistory> findByApplicationIdOrderByCreatedAtAsc(String applicationId);
}
