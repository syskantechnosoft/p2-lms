package com.lms.enterprise.modules.assessments.controller;

import com.lms.enterprise.common.ApiResponse;
import com.lms.enterprise.modules.assessments.dto.*;
import com.lms.enterprise.modules.assessments.service.AssessmentService;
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
@RequestMapping("/api/v1/assessments")
@Tag(name = "6. Assessments & Reporting", description = "Manage quizzes/assessments, submit attempts with auto-grading, and view grades")
public class AssessmentController {

    private final AssessmentService assessmentService;

    public AssessmentController(AssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @GetMapping("/course/{courseId}")
    @Operation(summary = "List assessments for a course")
    public ResponseEntity<ApiResponse<List<AssessmentResponse>>> listByCourse(@PathVariable Long courseId) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.listByCourse(courseId, SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get assessment details and questions")
    public ResponseEntity<ApiResponse<AssessmentResponse>> getAssessment(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.getAssessment(id, SecurityUtils.currentUser())));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Create an assessment with questions (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<AssessmentResponse>> createAssessment(@Valid @RequestBody CreateAssessmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Assessment created", assessmentService.createAssessment(request, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Delete an assessment (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<Void>> deleteAssessment(@PathVariable Long id) {
        assessmentService.deleteAssessment(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("Assessment deleted", null));
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit assessment answers for automatic grading")
    public ResponseEntity<ApiResponse<AttemptResponse>> submitAssessment(
            @PathVariable Long id,
            @Valid @RequestBody SubmitAssessmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Assessment graded", assessmentService.submitAssessment(id, request, SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}/attempts/my")
    @Operation(summary = "Get current user's attempts for an assessment")
    public ResponseEntity<ApiResponse<List<AttemptResponse>>> getMyAttempts(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.getMyAttempts(id, SecurityUtils.currentUser())));
    }

    @GetMapping("/attempts/my")
    @Operation(summary = "Get all assessment attempts for the current user")
    public ResponseEntity<ApiResponse<List<AttemptResponse>>> getAllMyAttempts() {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.getAllMyAttempts(SecurityUtils.currentUser())));
    }

    @GetMapping("/{id}/attempts")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Get all learner attempts for an assessment (ADMIN or owning TRAINER)")
    public ResponseEntity<ApiResponse<List<AttemptResponse>>> getAssessmentAttempts(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(assessmentService.getAssessmentAttempts(id, SecurityUtils.currentUser())));
    }
}
