package com.lms.enterprise.modules.learners.dto;

import jakarta.validation.constraints.NotNull;

public record EnrollRequest(
        @NotNull Long courseId,
        Long learnerId
) {}
