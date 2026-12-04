package com.lms.enterprise.modules.assessments.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateQuestionRequest(
        @NotBlank @Size(max = 1000) String prompt,
        @NotBlank @Size(max = 300) String optionA,
        @NotBlank @Size(max = 300) String optionB,
        @NotBlank @Size(max = 300) String optionC,
        @NotBlank @Size(max = 300) String optionD,
        @NotBlank @Pattern(regexp = "[ABCD]") String correctOption,
        @Min(1) Integer points
) {}
