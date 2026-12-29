package com.civicpulse.reporting.repository;

import com.civicpulse.reporting.entity.ReportingEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportingEventRepository extends JpaRepository<ReportingEvent, UUID> {
    boolean existsByEventKey(String eventKey);
    List<ReportingEvent> findAllByOrderByOccurredAtAsc();
}
