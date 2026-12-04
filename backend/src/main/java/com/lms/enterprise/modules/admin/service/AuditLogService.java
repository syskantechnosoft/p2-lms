package com.lms.enterprise.modules.admin.service;

import com.lms.enterprise.modules.admin.model.AuditLog;
import com.lms.enterprise.modules.admin.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public AuditLog record(String actorUsername, String actorRole, String action,
                           String resourceType, String resourceId, String details) {
        AuditLog log = new AuditLog();
        log.setActorUsername(actorUsername);
        log.setActorRole(actorRole);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setDetails(details);
        return auditLogRepository.save(log);
    }

    public List<AuditLog> getRecentLogs() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc();
    }
}
