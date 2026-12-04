package com.lms.enterprise.modules.assessments.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record SubmitAssessmentRequest(
        @NotNull Map<Long, String> answers
) {}
