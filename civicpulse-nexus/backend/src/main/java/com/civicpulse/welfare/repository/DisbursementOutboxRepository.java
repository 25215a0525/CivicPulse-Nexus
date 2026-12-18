package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.entity.DisbursementOutbox;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisbursementOutboxRepository extends JpaRepository<DisbursementOutbox, Long> {
    List<DisbursementOutbox> findByPublishedAtIsNullAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
        LocalDateTime now, Pageable pageable);
    java.util.Optional<DisbursementOutbox> findByDisbursementId(Long disbursementId);
}
