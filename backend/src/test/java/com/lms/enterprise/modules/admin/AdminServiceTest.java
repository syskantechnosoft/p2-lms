package com.lms.enterprise.modules.admin;

import com.lms.enterprise.TestFixtures;
import com.lms.enterprise.modules.admin.dto.AdminDashboardResponse;
import com.lms.enterprise.modules.admin.dto.SystemSettingResponse;
import com.lms.enterprise.modules.admin.dto.UpdateSettingRequest;
import com.lms.enterprise.modules.admin.model.AuditLog;
import com.lms.enterprise.modules.admin.model.SystemSetting;
import com.lms.enterprise.modules.admin.repository.AuditLogRepository;
import com.lms.enterprise.modules.admin.repository.SystemSettingRepository;
import com.lms.enterprise.modules.admin.service.AdminService;
import com.lms.enterprise.modules.admin.service.AuditLogService;
import com.lms.enterprise.modules.assessments.repository.AssessmentRepository;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.repository.CourseRepository;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;
import com.lms.enterprise.modules.learners.repository.EnrollmentRepository;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.model.User;
import com.lms.enterprise.modules.users.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private AssessmentRepository assessmentRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private SystemSettingRepository settingRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private Environment environment;
    @Mock private DataSource dataSource;

    @InjectMocks private AdminService adminService;

    @Test
    void dashboardAuditLogsAndSettings() throws Exception {
        Connection conn = mock(Connection.class);
        DatabaseMetaData meta = mock(DatabaseMetaData.class);
        when(dataSource.getConnection()).thenReturn(conn);
        when(conn.getMetaData()).thenReturn(meta);
        when(meta.getDatabaseProductName()).thenReturn("H2");
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        when(userRepository.count()).thenReturn(4L);
        when(userRepository.countByActive(true)).thenReturn(4L);
        when(userRepository.countByRole(any())).thenReturn(1L);
        when(courseRepository.count()).thenReturn(3L);
        when(courseRepository.countByStatus(CourseStatus.PUBLISHED)).thenReturn(2L);
        when(enrollmentRepository.count()).thenReturn(2L);
        when(enrollmentRepository.countByStatus(EnrollmentStatus.COMPLETED)).thenReturn(1L);
        when(assessmentRepository.count()).thenReturn(1L);
        when(auditLogRepository.count()).thenReturn(5L);

        AdminDashboardResponse dash = adminService.getDashboard();
        assertThat(dash.activeProfile()).isEqualTo("dev");
        assertThat(dash.databaseProduct()).isEqualTo("H2");
        assertThat(dash.totalUsers()).isEqualTo(4L);

        AuditLog log = new AuditLog();
        log.setId(1L);
        log.setActorUsername("admin");
        log.setActorRole("ADMIN");
        log.setAction("LOGIN");
        log.setResourceType("AUTH");
        when(auditLogService.getRecentLogs()).thenReturn(List.of(log));
        assertThat(adminService.getAuditLogs()).hasSize(1);

        SystemSetting setting = new SystemSetting();
        setting.setId(1L);
        setting.setSettingKey("site.name");
        setting.setSettingValue("LMS");
        when(settingRepository.findAll()).thenReturn(List.of(setting));
        assertThat(adminService.getAllSettings()).hasSize(1);

        User admin = TestFixtures.user(1L, "admin", Role.ADMIN);
        when(settingRepository.findBySettingKey("site.name")).thenReturn(Optional.of(setting));
        when(settingRepository.findBySettingKey("new.key")).thenReturn(Optional.empty());
        when(settingRepository.save(any(SystemSetting.class))).thenAnswer(inv -> inv.getArgument(0));

        SystemSettingResponse updated = adminService.upsertSetting("site.name",
                new UpdateSettingRequest("Enterprise LMS", "Title"), TestFixtures.details(admin));
        assertThat(updated.settingValue()).isEqualTo("Enterprise LMS");

        SystemSettingResponse created = adminService.upsertSetting("new.key",
                new UpdateSettingRequest("true", null), TestFixtures.details(admin));
        assertThat(created.settingKey()).isEqualTo("new.key");
    }
}
