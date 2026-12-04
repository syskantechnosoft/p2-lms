package com.lms.enterprise.modules.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateSettingRequest(
        @NotBlank @Size(max = 500) String settingValue,
        @Size(max = 255) String description
) {}
