package com.lms.enterprise.modules.content.dto;

import com.lms.enterprise.modules.content.model.ContentType;
import com.lms.enterprise.modules.content.model.LessonContent;

public record LessonResponse(
        Long id,
        Long moduleId,
        String title,
        ContentType contentType,
        String contentBody,
        String resourceUrl,
        int durationMinutes,
        int sortOrder
) {
    public static LessonResponse from(LessonContent lesson) {
        return new LessonResponse(
                lesson.getId(),
                lesson.getModule().getId(),
                lesson.getTitle(),
                lesson.getContentType(),
                lesson.getContentBody(),
                lesson.getResourceUrl(),
                lesson.getDurationMinutes(),
                lesson.getSortOrder()
        );
    }
}
