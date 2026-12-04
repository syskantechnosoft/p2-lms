package com.lms.enterprise.modules.admin.dto;

import com.lms.enterprise.modules.admin.model.AuditLog;
import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String actorUsername,
        String actorRole,
        String action,
        String resourceType,
        String resourceId,
        String details,
        Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getActorUsername(),
                log.getActorRole(),
                log.getAction(),
                log.getResourceType(),
                log.getResourceId(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }
}
