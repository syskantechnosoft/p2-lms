package com.lms.enterprise.modules.users.controller;

import com.lms.enterprise.common.ApiResponse;
import com.lms.enterprise.modules.users.dto.CreateUserRequest;
import com.lms.enterprise.modules.users.dto.UpdateUserRequest;
import com.lms.enterprise.modules.users.dto.UserResponse;
import com.lms.enterprise.modules.users.model.Role;
import com.lms.enterprise.modules.users.service.UserService;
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
@RequestMapping("/api/v1/users")
@Tag(name = "2. User Management", description = "Manage platform users, profiles, roles, and active status")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List and filter users (ADMIN only)")
    public ResponseEntity<ApiResponse<List<UserResponse>>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.ok(userService.listUsers(role, active, search)));
    }

    @GetMapping("/learners")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    @Operation(summary = "List active learners for enrollment (ADMIN, TRAINER)")
    public ResponseEntity<ApiResponse<List<UserResponse>>> listLearners(
            @RequestParam(required = false) String search) {
        return ResponseEntity.ok(ApiResponse.ok(userService.listUsers(Role.LEARNER, true, search)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user profile by ID (ADMIN or self)")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getUserById(id, SecurityUtils.currentUser())));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create a new user with specified role (ADMIN only)")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse created = userService.createUser(request, SecurityUtils.currentUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("User created", created));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user profile (ADMIN or self; only ADMIN can modify role/status)")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("User updated", userService.updateUser(id, request, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Activate or deactivate a user (ADMIN only)")
    public ResponseEntity<ApiResponse<UserResponse>> updateStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {
        return ResponseEntity.ok(ApiResponse.ok("User status updated", userService.updateStatus(id, active, SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Assign a role to a user (ADMIN only)")
    public ResponseEntity<ApiResponse<UserResponse>> updateRole(
            @PathVariable Long id,
            @RequestParam Role role) {
        return ResponseEntity.ok(ApiResponse.ok("User role updated", userService.updateRole(id, role, SecurityUtils.currentUser())));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a user (ADMIN only)")
    public ResponseEntity<ApiResponse<Void>> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id, SecurityUtils.currentUser());
        return ResponseEntity.ok(ApiResponse.ok("User deleted", null));
    }
}
