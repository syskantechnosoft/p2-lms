package com.lms.enterprise.modules.admin.service;

import com.lms.enterprise.modules.admin.dto.*;
import com.lms.enterprise.modules.admin.model.SystemSetting;
import com.lms.enterprise.modules.admin.repository.AuditLogRepository;
import com.lms.enterprise.modules.admin.repository.SystemSettingRepository;
import com.lms.enterprise.modules.assessments.repository.AssessmentRepository;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.repository.CourseRepository;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.learners.repository.EnrollmentRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.repository.UserRepository;
import com.lms.enterprise.security.CustomUserDetails;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class AdminService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AssessmentRepository assessmentRepository;
    private final AuditLogRepository auditLogRepository;
    private final SystemSettingRepository settingRepository;
    private final AuditLogService auditLogService;
    private final Environment environment;
    private final DataSource dataSource;

    public AdminService(UserRepository userRepository,
                        CourseRepository courseRepository,
                        EnrollmentRepository enrollmentRepository,
                        AssessmentRepository assessmentRepository,
                        AuditLogRepository auditLogRepository,
                        SystemSettingRepository settingRepository,
                        AuditLogService auditLogService,
                        Environment environment,
                        DataSource dataSource) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.assessmentRepository = assessmentRepository;
        this.auditLogRepository = auditLogRepository;
        this.settingRepository = settingRepository;
        this.auditLogService = auditLogService;
        this.environment = environment;
        this.dataSource = dataSource;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        Map<String, Long> byRole = new LinkedHashMap<>();
        for (Role role : Role.values()) {
            byRole.put(role.name(), userRepository.countByRole(role));
        }

        String[] profiles = environment.getActiveProfiles();
        String activeProfile = profiles.length > 0 ? String.join(",", profiles) : "default";
        String dbProduct = resolveDatabaseProduct();

        return new AdminDashboardResponse(
                activeProfile,
                dbProduct,
                userRepository.count(),
                userRepository.countByActive(true),
                byRole,
                courseRepository.count(),
                courseRepository.countByStatus(CourseStatus.PUBLISHED),
                enrollmentRepository.count(),
                enrollmentRepository.countByStatus(EnrollmentStatus.COMPLETED),
                assessmentRepository.count(),
                auditLogRepository.count()
        );
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditLogs() {
        return auditLogService.getRecentLogs().stream()
                .map(AuditLogResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SystemSettingResponse> getAllSettings() {
        return settingRepository.findAll().stream()
                .map(SystemSettingResponse::from)
                .toList();
    }

    public SystemSettingResponse upsertSetting(String key, UpdateSettingRequest request, CustomUserDetails actor) {
        SystemSetting setting = settingRepository.findBySettingKey(key.trim())
                .orElseGet(() -> {
                    SystemSetting created = new SystemSetting();
                    created.setSettingKey(key.trim());
                    return created;
                });

        setting.setSettingValue(request.settingValue().trim());
        if (request.description() != null) {
            setting.setDescription(request.description().trim());
        }
        setting.setUpdatedBy(actor.getUsername());

        SystemSetting saved = settingRepository.save(setting);
        auditLogService.record(actor.getUsername(), actor.getRole().name(), "UPDATE_SETTING",
                "SETTING", saved.getSettingKey(), "Updated setting " + saved.getSettingKey() + "=" + saved.getSettingValue());
        return SystemSettingResponse.from(saved);
    }

    private String resolveDatabaseProduct() {
        Connection conn = null;
        try {
            conn = DataSourceUtils.getConnection(dataSource);
            return conn.getMetaData().getDatabaseProductName();
        } catch (Exception ex) {
            return "Unknown";
        } finally {
            if (conn != null) {
                DataSourceUtils.releaseConnection(conn, dataSource);
            }
        }
    }
}
