package com.lms.enterprise;

import com.lms.enterprise.modules.admin.service.AdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev-sqlite")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:sqlite:target/test-lms-sqlite.db",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class SqliteProfileIntegrationTest {

    @Autowired
    private AdminService adminService;

    @Test
    void sqliteProfileBootsAndSeedsData() {
        var dashboard = adminService.getDashboard();
        assertThat(dashboard.activeProfile()).contains("dev-sqlite");
        assertThat(dashboard.databaseProduct()).containsIgnoringCase("SQLite");
        assertThat(dashboard.totalUsers()).isGreaterThanOrEqualTo(4L);
        assertThat(dashboard.totalCourses()).isGreaterThanOrEqualTo(3L);
    }
}
