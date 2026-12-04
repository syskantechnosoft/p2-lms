package com.lms.enterprise.modules.courses.controller;

import com.lms.enterprise.common.ApiResponse;
import com.lms.enterprise.modules.courses.dto.CourseResponse;
import com.lms.enterprise.modules.courses.dto.CreateCourseRequest;
import com.lms.enterprise.modules.courses.dto.UpdateCourseRequest;
import com.lms.enterprise.modules.courses.model.CourseStatus;
import com.lms.enterprise.modules.courses.service.CourseService;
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
@RequestMapping("/api/v1/courses")
@Tag(name = "3. Course Management", description = "Create, browse, publish, update, and archive LMS courses")
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    @GetMapping("/public")
    @Operation(summary = "Browse published courses without authentication")
    public ResponseEntity<ApiResponse<List<CourseResponse>>> listPublicCourses() {
        return ResponseEntity.ok(ApiResponse.ok(courseService.listPublicCourses()));
    }

    @GetMapping
    @Operation(summary = "List courses filtered by status, category, or search term")
    public ResponseEntity<ApiResponse<List<CourseResponse>>> listCourses(
            @RequestParam(required = false) CourseStatus status,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.listCourses(status, category, search, SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get course details by ID")
    public ResponseEntity<ApiResponse<CourseResponse>> getCourse(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(courseService.getCourse(id, SecurityUtils.currentUser())));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Create a new course (ADMIN, TRAINER)")
    public ResponseEntity<ApiResponse<CourseResponse>> createCourse(@Valid @RequestBody CreateCourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Course created", courseService.createCourse(request, SecurityUtils.currentUser())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Update a course (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<CourseResponse>> updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCourseRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Course updated", courseService.updateCourse(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Publish, draft, or archive a course (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<CourseResponse>> updateStatus(
            @PathVariable Long id,
            @RequestParam CourseStatus status) {
        return ResponseEntity.ok(ApiResponse.ok("Course status updated", courseService.updateCourseStatus(id, status, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Delete a course (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<Void>> deleteCourse(@PathVariable Long id) {
        courseService.deleteCourse(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Course deleted", null));
    }
}
