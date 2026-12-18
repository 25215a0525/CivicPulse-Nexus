package com.civicpulse.welfare.repository;

import com.civicpulse.welfare.entity.AuditLog;
import java.util.Optional;
import org.springframework.data.repository.Repository;

public interface AuditLogRepository extends Repository<AuditLog, Long> {
    <S extends AuditLog> S save(S log);
    Optional<AuditLog> findById(Long id);
}
