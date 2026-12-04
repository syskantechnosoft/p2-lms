package com.lms.enterprise.modules.content.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateModuleRequest(
        @NotBlank @Size(min = 2, max = 160) String title,
        @Size(max = 1000) String description,
        @Min(1) Integer sortOrder
) {}
