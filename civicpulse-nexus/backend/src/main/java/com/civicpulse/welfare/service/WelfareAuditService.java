package com.civicpulse.welfare.service;

import com.civicpulse.welfare.entity.AuditLog;
import com.civicpulse.welfare.repository.AuditLogRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class WelfareAuditService {
    private final AuditLogRepository repository;

    public WelfareAuditService(AuditLogRepository repository) { this.repository = repository; }

    public void record(String action, String entity, Object entityId, String details) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String actor = authentication == null || !authentication.isAuthenticated()
            ? "system" : authentication.getName();
        repository.save(new AuditLog(actor, action, entity, String.valueOf(entityId), details));
    }
}
