package com.lms.enterprise.modules.content.dto;

import com.lms.enterprise.modules.content.model.CourseModule;

import java.util.List;

public record CourseModuleResponse(
        Long id,
        Long courseId,
        String title,
        String description,
        int sortOrder,
        List<LessonResponse> lessons
) {
    public static CourseModuleResponse from(CourseModule module, List<LessonResponse> lessons) {
        return new CourseModuleResponse(
                module.getId(),
                module.getCourse().getId(),
                module.getTitle(),
                module.getDescription(),
                module.getSortOrder(),
                lessons
        );
    }
}
