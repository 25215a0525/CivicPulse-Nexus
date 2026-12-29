package com.civicpulse.repository;

import com.civicpulse.entity.DomainEventOutbox;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface DomainEventOutboxRepository extends JpaRepository<DomainEventOutbox, Long> {
    boolean existsByEventKey(String eventKey);

    Optional<DomainEventOutbox> findByEventKey(String eventKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select event from DomainEventOutbox event
        where event.publishedAt is null and event.nextAttemptAt <= :now
        order by event.createdAt asc
        """)
    List<DomainEventOutbox> findPending(@Param("now") LocalDateTime now, Pageable pageable);
}
