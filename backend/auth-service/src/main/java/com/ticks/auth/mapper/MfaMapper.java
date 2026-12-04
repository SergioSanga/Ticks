package com.ticks.auth.mapper;

import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.entity.MfaSettingEntity;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MfaMapper {

    default MfaStatusResponse toStatusResponse(MfaSettingEntity setting) {
        if (setting == null) {
            return disabledResponse();
        }
        return new MfaStatusResponse(
                setting.isEnabled(),
                setting.getMethod() != null ? setting.getMethod().name() : null,
                setting.getEmail()
        );
    }

    default MfaStatusResponse disabledResponse() {
        return new MfaStatusResponse(false, null, null);
    }
}
