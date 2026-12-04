package com.lms.enterprise.modules.assessments.dto;

import com.lms.enterprise.modules.assessments.model.Assessment;

import java.util.List;

public record AssessmentResponse(
        Long id,
        Long courseId,
        String courseCode,
        String courseTitle,
        String title,
        String description,
        int passingScore,
        int timeLimitMinutes,
        boolean published,
        List<QuestionDto> questions
) {
    public static AssessmentResponse from(Assessment a, List<QuestionDto> questions) {
        return new AssessmentResponse(
                a.getId(),
                a.getCourse().getId(),
                a.getCourse().getCode(),
                a.getCourse().getTitle(),
                a.getTitle(),
                a.getDescription(),
                a.getPassingScore(),
                a.getTimeLimitMinutes(),
                a.isPublished(),
                questions
        );
    }
}
