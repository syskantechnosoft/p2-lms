package com.lms.enterprise.modules.admin.controller;

import com.lms.enterprise.common.ApiResponse;
import com.lms.enterprise.modules.admin.dto.*;
import com.lms.enterprise.modules.admin.service.AdminService;
import com.lms.enterprise.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "7. Administration", description = "System dashboard, audit logs, and platform configuration settings (ADMIN only)")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get system health, environment profile, database type, and platform KPIs")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboard()));
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "Retrieve recent security and domain audit logs")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> getAuditLogs() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAuditLogs()));
    }

    @GetMapping("/settings")
    @Operation(summary = "List all system configuration settings")
    public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> getSettings() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAllSettings()));
    }

    @PutMapping("/settings/{key}")
    @Operation(summary = "Create or update a system setting by key")
    public ResponseEntity<ApiResponse<SystemSettingResponse>> upsertSetting(
            @PathVariable String key,
            @Valid @RequestBody UpdateSettingRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Setting updated",
                adminService.upsertSetting(key, request, SecurityUtils.currentUser())));
    }
}
