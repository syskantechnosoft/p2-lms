package com.lms.enterprise.modules.users.dto;

import com.lms.enterprise.modules.users.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(min = 2, max = 120) String fullName,
        @Email @Size(max = 120) String email,
        @Size(max = 100) String department,
        @Size(max = 500) String bio,
        Role role,
        Boolean active
) {}
