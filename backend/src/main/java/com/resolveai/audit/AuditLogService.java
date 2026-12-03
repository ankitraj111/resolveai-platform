package com.resolveai.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Records security-sensitive and human-review events into {@code audit_logs}.
 */
@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void record(
            UUID organizationId,
            UUID userId,
            String action,
            String resourceType,
            UUID resourceId,
            Map<String, Object> details
    ) {
        AuditLog entry = new AuditLog(
                organizationId,
                userId,
                action,
                resourceType,
                resourceId,
                details,
                null
        );
        auditLogRepository.save(entry);
    }
}
