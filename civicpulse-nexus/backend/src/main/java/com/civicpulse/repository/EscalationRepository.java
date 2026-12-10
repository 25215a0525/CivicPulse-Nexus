package com.civicpulse.repository;

import com.civicpulse.entity.Escalation;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface EscalationRepository extends JpaRepository<Escalation, Long> {
    @Modifying
    @Transactional
    @Query("delete from Escalation e where e.grievance.id = :grievanceId")
    void deleteForGrievance(String grievanceId);
}
