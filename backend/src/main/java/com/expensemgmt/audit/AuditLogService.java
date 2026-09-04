package com.expensemgmt.audit;

import com.expensemgmt.entity.AuditLog;
import com.expensemgmt.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Recorded in its own REQUIRES_NEW transaction so an audit write is durable
     * even if the surrounding business transaction later rolls back for an
     * unrelated reason, and so an audit failure never blocks the record's own
     * best-effort logging semantics from the caller's perspective.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Long userId, String entity, Long entityId, String action, String oldValue, String newValue) {
        auditLogRepository.save(new AuditLog(userId, entity, entityId, action, oldValue, newValue));
    }
}
