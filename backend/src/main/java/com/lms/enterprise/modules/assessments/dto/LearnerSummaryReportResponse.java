package com.lms.enterprise.modules.assessments.dto;

public record LearnerSummaryReportResponse(
        long enrolledCount,
        long inProgressCount,
        long completedCount,
        double averageProgressPercent,
        long attemptsCount,
        long passedAttemptsCount,
        double averageScorePercent
) {}
