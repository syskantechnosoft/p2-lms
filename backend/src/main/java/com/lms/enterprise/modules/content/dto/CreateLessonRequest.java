package com.lms.enterprise.modules.content.dto;

import com.lms.enterprise.modules.content.model.ContentType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateLessonRequest(
        @NotBlank @Size(min = 2, max = 160) String title,
        @NotNull ContentType contentType,
        @Size(max = 4000) String contentBody,
        @Size(max = 500) String resourceUrl,
        @Min(1) Integer durationMinutes,
        @Min(1) Integer sortOrder
) {}
