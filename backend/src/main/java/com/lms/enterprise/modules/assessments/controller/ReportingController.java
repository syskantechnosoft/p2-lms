package com.lms.enterprise.modules.assessments.controller;

import com.lms.enterprise.common.ApiResponse;
import com.lms.enterprise.modules.assessments.dto.CourseReportResponse;
import com.lms.enterprise.modules.assessments.dto.LearnerSummaryReportResponse;
import com.lms.enterprise.modules.assessments.dto.PlatformReportResponse;
import com.lms.enterprise.modules.assessments.service.ReportingService;
import com.lms.enterprise.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "6. Assessments & Reporting", description = "Analytics, course completion, and learner summary reports")
public class ReportingController {

    private final ReportingService reportingService;

    public ReportingController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Get platform or trainer KPI overview report (ADMIN, TRAINER)")
    public ResponseEntity<ApiResponse<PlatformReportResponse>> getOverview() {
        return ResponseEntity.ok(ApiResponse.ok(reportingService.getPlatformOverview(SecurityUtils.currentUser())));
    }

    @GetMapping("/courses")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "Get per-course enrollment, completion, and assessment score report (ADMIN, TRAINER)")
    public ResponseEntity<ApiResponse<List<CourseReportResponse>>> getCourseReports() {
        return ResponseEntity.ok(ApiResponse.ok(reportingService.getCourseReports(SecurityUtils.currentUser())));
    }

    @GetMapping("/my-summary")
    @Operation(summary = "Get personal learning progress and assessment summary")
    public ResponseEntity<ApiResponse<LearnerSummaryReportResponse>> getLearnerSummary() {
        return ResponseEntity.ok(ApiResponse.ok(reportingService.getLearnerSummary(SecurityUtils.currentUser())));
    }
}
