package com.lms.enterprise.modules.admin.dto;

import java.util.Map;

public record AdminDashboardResponse(
        String activeProfile,
        String databaseProduct,
        long totalUsers,
        long activeUsers,
        Map<String, Long> usersByRole,
        long totalCourses,
        long publishedCourses,
        long totalEnrollments,
        long completedEnrollments,
        long totalAssessments,
        long totalAuditLogs
) {}
