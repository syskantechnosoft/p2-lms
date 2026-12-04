package com.lms.enterprise.modules.courses.dto;

import com.lms.enterprise.modules.courses.model.Course;
import com.lms.enterprise.modules.courses.model.CourseLevel;
import com.lms.enterprise.modules.courses.model.CourseStatus;

import java.time.Instant;

public record CourseResponse(
        Long id,
        String code,
        String title,
        String description,
        String category,
        CourseLevel level,
        CourseStatus status,
        int durationHours,
        Long trainerId,
        String trainerName,
        String trainerUsername,
        Instant createdAt,
        Instant updatedAt
) {
    public static CourseResponse from(Course course) {
        return new CourseResponse(
                course.getId(),
                course.getCode(),
                course.getTitle(),
                course.getDescription(),
                course.getCategory(),
                course.getLevel(),
                course.getStatus(),
                course.getDurationHours(),
                course.getTrainer().getId(),
                course.getTrainer().getFullName(),
                course.getTrainer().getUsername(),
                course.getCreatedAt(),
                course.getUpdatedAt()
        );
    }
}
