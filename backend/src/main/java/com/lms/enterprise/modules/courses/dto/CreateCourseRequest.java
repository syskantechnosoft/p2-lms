package com.lms.enterprise.modules.courses.dto;

import com.lms.enterprise.modules.courses.model.CourseLevel;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCourseRequest(
        @NotBlank @Size(min = 2, max = 30) String code,
        @NotBlank @Size(min = 3, max = 160) String title,
        @NotBlank @Size(min = 10, max = 2000) String description,
        @NotBlank @Size(max = 80) String category,
        @NotNull CourseLevel level,
        CourseStatus status,
        @Min(1) int durationHours,
        Long trainerId
) {}
