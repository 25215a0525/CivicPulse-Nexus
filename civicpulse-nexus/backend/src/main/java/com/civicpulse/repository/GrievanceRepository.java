package com.civicpulse.repository;

import com.civicpulse.entity.Grievance;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GrievanceRepository extends JpaRepository<Grievance, String> {
    List<Grievance> findByStatusNotIn(List<String> statuses);

    @Query("""
        SELECT g FROM Grievance g
        WHERE (:query IS NULL OR LOWER(g.id) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(g.description) LIKE LOWER(CONCAT('%', :query, '%'))
            OR LOWER(g.location) LIKE LOWER(CONCAT('%', :query, '%')))
          AND (:category IS NULL OR g.category = :category)
          AND (:severity IS NULL OR g.severity = :severity)
          AND (:status IS NULL OR g.status = :status)
        """)
    Page<Grievance> search(@Param("query") String query,
                           @Param("category") String category,
                           @Param("severity") String severity,
                           @Param("status") String status,
                           Pageable pageable);
}
