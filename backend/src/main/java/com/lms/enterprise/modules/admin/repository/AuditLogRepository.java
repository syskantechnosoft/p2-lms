package com.lms.enterprise.modules.admin.repository;

import com.lms.enterprise.modules.admin.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findTop100ByOrderByCreatedAtDesc();
    List<AuditLog> findByActorUsernameOrderByCreatedAtDesc(String actorUsername);
}
