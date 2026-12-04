package com.lms.enterprise.modules.users.dto;

import com.lms.enterprise.modules.users.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 60) String username,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 6, max = 100) String password,
        @NotBlank @Size(min = 2, max = 120) String fullName,
        @NotNull Role role,
        @Size(max = 100) String department,
        @Size(max = 500) String bio
) {}
