package com.lms.enterprise.modules.learners.controller;

import com.lms.enterprise.common.ApiResponse;
import com.lms.enterprise.modules.learners.dto.EnrollRequest;
import com.lms.enterprise.modules.learners.dto.EnrollmentResponse;
import com.lms.enterprise.modules.learners.service.EnrollmentService;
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
@RequestMapping("/api/v1/enrollments")
@Tag(name = "4. Learner Management", description = "Enroll learners in courses, track lesson completion, and view progress")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    @Operation(summary = "Enroll in a published course (or enroll a learner as ADMIN/TRAINER)")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> enroll(@Valid @RequestBody EnrollRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Enrolled successfully", enrollmentService.enroll(request, SecurityUtils.currentUser())));
    }

    @GetMapping("/my")
    @Operation(summary = "List enrollments and progress for the current user")
    public ResponseEntity<ApiResponse<List<EnrollmentResponse>>> myEnrollments() {
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getMyEnrollments(SecurityUtils.currentUser())));
    }

    @GetMapping("/course/{courseId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "List all enrollments for a course (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<List<EnrollmentResponse>>> courseEnrollments(@PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getCourseEnrollments(courseId, SecurityUtils.currentUser())));
    }

    @GetMapping("/{enrollmentId}")
    @Operation(summary = "Get a specific enrollment with completed lesson IDs")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> getEnrollment(@PathVariable Long enrollmentId) {
        return ResponseEntity.ok(ApiResponse.ok(enrollmentService.getEnrollment(enrollmentId, SecurityUtils.currentUser())));
    }

    @PostMapping("/{enrollmentId}/lessons/{lessonId}/complete")
    @Operation(summary = "Mark a lesson as completed and recalculate course progress")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> completeLesson(
            @PathVariable Long enrollmentId,
            @PathVariable Long lessonId) {
        return ResponseEntity.ok(ApiResponse.ok("Lesson marked complete",
                enrollmentService.completeLesson(enrollmentId, lessonId, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{enrollmentId}/drop")
    @Operation(summary = "Drop a course enrollment")
    public ResponseEntity<ApiResponse<EnrollmentResponse>> dropEnrollment(@PathVariable Long enrollmentId) {
        return ResponseEntity.ok(ApiResponse.ok("Enrollment dropped",
                enrollmentService.dropEnrollment(enrollmentId, SecurityUtils.currentUser())));
    }
}
