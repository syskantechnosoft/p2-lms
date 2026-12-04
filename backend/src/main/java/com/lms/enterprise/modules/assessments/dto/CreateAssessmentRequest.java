package com.lms.enterprise.modules.assessments.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateAssessmentRequest(
        @NotNull Long courseId,
        @NotBlank @Size(min = 3, max = 160) String title,
        @Size(max = 1000) String description,
        @Min(1) @Max(100) Integer passingScore,
        @Min(1) Integer timeLimitMinutes,
        Boolean published,
        @NotEmpty @Valid List<CreateQuestionRequest> questions
) {}
