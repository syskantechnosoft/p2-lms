package com.lms.enterprise.modules.auth.dto;

import com.lms.enterprise.modules.users.dto.UserResponse;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserResponse user
) {}
