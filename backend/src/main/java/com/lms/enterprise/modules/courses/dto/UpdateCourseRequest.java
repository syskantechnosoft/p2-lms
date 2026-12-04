package com.lms.enterprise.modules.courses.dto;

import com.lms.enterprise.modules.courses.model.CourseLevel;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UpdateCourseRequest(
        @Size(min = 3, max = 160) String title,
        @Size(min = 10, max = 2000) String description,
        @Size(max = 80) String category,
        CourseLevel level,
        CourseStatus status,
        @Min(1) Integer durationHours,
        Long trainerId
) {}
