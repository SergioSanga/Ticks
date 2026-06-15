package com.ticks.auth.mapper;

import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.entity.MfaSettingEntity;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MfaMapper {

    MfaStatusResponse toStatusResponse(MfaSettingEntity setting);

    default MfaStatusResponse disabledResponse() {
        return new MfaStatusResponse(false, null, null);
    }
}
