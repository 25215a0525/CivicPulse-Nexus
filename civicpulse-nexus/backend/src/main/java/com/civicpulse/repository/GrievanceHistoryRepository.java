package com.civicpulse.repository;

import com.civicpulse.entity.GrievanceHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface GrievanceHistoryRepository extends JpaRepository<GrievanceHistory, Long> {
    List<GrievanceHistory> findByGrievance_IdOrderByCreatedAtAsc(String grievanceId);
    @Modifying
    @Transactional
    @Query("delete from GrievanceHistory h where h.grievance.id = :grievanceId")
    void deleteForGrievance(String grievanceId);
}
