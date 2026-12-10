package com.civicpulse.repository;

import com.civicpulse.entity.Approval;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRepository extends JpaRepository<Approval, Long> {
    List<Approval> findByApplicationIdOrderByCreatedAtAsc(String applicationId);
}
