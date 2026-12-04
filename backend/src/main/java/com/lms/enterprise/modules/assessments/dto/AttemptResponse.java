package com.lms.enterprise.modules.assessments.dto;

import com.lms.enterprise.modules.assessments.model.AssessmentAttempt;
import java.time.Instant;

public record AttemptResponse(
        Long id,
        Long assessmentId,
        String assessmentTitle,
        Long courseId,
        String courseTitle,
        Long learnerId,
        String learnerName,
        int scorePercent,
        int earnedPoints,
        int totalPoints,
        boolean passed,
        Instant submittedAt
) {
    public static AttemptResponse from(AssessmentAttempt attempt) {
        return new AttemptResponse(
                attempt.getId(),
                attempt.getAssessment().getId(),
                attempt.getAssessment().getTitle(),
                attempt.getAssessment().getCourse().getId(),
                attempt.getAssessment().getCourse().getTitle(),
                attempt.getLearner().getId(),
                attempt.getLearner().getFullName(),
                attempt.getScorePercent(),
                attempt.getEarnedPoints(),
                attempt.getTotalPoints(),
                attempt.isPassed(),
                attempt.getSubmittedAt()
        );
    }
}
