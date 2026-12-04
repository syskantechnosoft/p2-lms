package com.lms.enterprise.modules.content.controller;

import com.lms.enterprise.common.ApiResponse;
import com.lms.enterprise.modules.content.dto.*;
import com.lms.enterprise.modules.content.service.ContentService;
import com.lms.enterprise.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "5. Content Management", description = "Manage course modules, lessons, and learning resources")
public class ContentController {

    private final ContentService contentService;

    public ContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/courses/{courseId}/modules")
    @Operation(summary = "Get full syllabus (modules and lessons) for a course")
    public ResponseEntity<ApiResponse<List<CourseModuleResponse>>> getCourseSyllabus(@PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok(contentService.getCourseSyllabus(courseId, SecurityUtils.currentUser())));
    }

    @PostMapping("/courses/{courseId}/modules")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Add a module to a course (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<CourseModuleResponse>> createModule(
            @PathVariable Long courseId,
            @Valid @RequestBody CreateModuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Module created", contentService.createModule(courseId, request, SecurityUtils.currentUser())));
    }

    @PutMapping("/modules/{moduleId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Update a course module (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<CourseModuleResponse>> updateModule(
            @PathVariable Long moduleId,
            @Valid @RequestBody CreateModuleRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Module updated", contentService.updateModule(moduleId, request, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/modules/{moduleId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Delete a course module (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<Void>> deleteModule(@PathVariable Long moduleId) {
        contentService.deleteModule(moduleId, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Module deleted", null));
    }

    @PostMapping("/modules/{moduleId}/lessons")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Add a lesson content item to a module (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<LessonResponse>> createLesson(
            @PathVariable Long moduleId,
            @Valid @RequestBody CreateLessonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Lesson created", contentService.createLesson(moduleId, request, SecurityUtils.currentUser())));
    }

    @PutMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Update a lesson content item (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<LessonResponse>> updateLesson(
            @PathVariable Long lessonId,
            @Valid @RequestBody CreateLessonRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Lesson updated", contentService.updateLesson(lessonId, request, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/lessons/{lessonId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Delete a lesson content item (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<Void>> deleteLesson(@PathVariable Long lessonId) {
        contentService.deleteLesson(lessonId, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Lesson deleted", null));
    }
}
