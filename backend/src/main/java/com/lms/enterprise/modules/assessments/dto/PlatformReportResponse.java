package com.lms.enterprise.modules.assessments.dto;

public record PlatformReportResponse(
        long totalCourses,
        long publishedCourses,
        long totalLearners,
        long totalEnrollments,
        long completedEnrollments,
        double completionRatePercent,
        long totalAttempts,
        double averageScorePercent,
        double passRatePercent
) {}
