package com.lms.enterprise.modules.learners.dto;

import com.lms.enterprise.modules.learners.model.Enrollment;
import com.lms.enterprise.modules.learners.model.EnrollmentStatus;

import java.time.Instant;
import java.util.List;

public record EnrollmentResponse(
        Long id,
        Long learnerId,
        String learnerName,
        String learnerUsername,
        Long courseId,
        String courseCode,
        String courseTitle,
        EnrollmentStatus status,
        int progressPercent,
        Instant enrolledAt,
        Instant completedAt,
        List<Long> completedLessonIds
) {
    public static EnrollmentResponse from(Enrollment enrollment, List<Long> completedLessonIds) {
        return new EnrollmentResponse(
                enrollment.getId(),
                enrollment.getLearner().getId(),
                enrollment.getLearner().getFullName(),
                enrollment.getLearner().getUsername(),
                enrollment.getCourse().getId(),
                enrollment.getCourse().getCode(),
                enrollment.getCourse().getTitle(),
                enrollment.getStatus(),
                enrollment.getProgressPercent(),
                enrollment.getEnrolledAt(),
                enrollment.getCompletedAt(),
                completedLessonIds
        );
    }
}
