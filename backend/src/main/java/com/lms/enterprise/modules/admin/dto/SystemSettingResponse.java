package com.lms.enterprise.modules.admin.dto;

import com.lms.enterprise.modules.admin.model.SystemSetting;
import java.time.Instant;

public record SystemSettingResponse(
        Long id,
        String settingKey,
        String settingValue,
        String description,
        String updatedBy,
        Instant updatedAt
) {
    public static SystemSettingResponse from(SystemSetting s) {
        return new SystemSettingResponse(
                s.getId(),
                s.getSettingKey(),
                s.getSettingValue(),
                s.getDescription(),
                s.getUpdatedBy(),
                s.getUpdatedAt()
        );
    }
}
