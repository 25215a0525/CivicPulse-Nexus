package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.entity.WelfareScheme;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WelfareSchemeRepository extends JpaRepository<WelfareScheme, Long> {
    boolean existsByCodeIgnoreCase(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from WelfareScheme s where s.id = :id")
    Optional<WelfareScheme> findByIdForUpdate(@Param("id") Long id);
}
