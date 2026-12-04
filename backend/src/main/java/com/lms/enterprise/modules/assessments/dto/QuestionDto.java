package com.lms.enterprise.modules.assessments.dto;

import com.lms.enterprise.modules.assessments.model.Question;

public record QuestionDto(
        Long id,
        String prompt,
        String optionA,
        String optionB,
        String optionC,
        String optionD,
        String correctOption,
        int points
) {
    public static QuestionDto from(Question q, boolean hideCorrectOption) {
        return new QuestionDto(
                q.getId(),
                q.getPrompt(),
                q.getOptionA(),
                q.getOptionB(),
                q.getOptionC(),
                q.getOptionD(),
                hideCorrectOption ? null : q.getCorrectOption(),
                q.getPoints()
        );
    }
}
