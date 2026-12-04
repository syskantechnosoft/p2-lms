package com.lms.enterprise.modules.assessments.dto;

import com.lms.enterprise.modules.courses.model.CourseStatus;

public record CourseReportResponse(
        Long courseId,
        String courseCode,
        String courseTitle,
        String trainerName,
        CourseStatus status,
        long enrolledCount,
        long completedCount,
        double averageProgressPercent,
        long assessmentCount,
        long attemptCount,
        double averageAssessmentScore
) {}
