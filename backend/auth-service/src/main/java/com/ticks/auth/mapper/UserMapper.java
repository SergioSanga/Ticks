package com.ticks.auth.mapper;

import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.UserEntity;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(UserEntity user);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "accessToken", source = "accessToken")
    @Mapping(target = "refreshToken", source = "refreshToken")
    @Mapping(target = "expiresIn", source = "expiresIn")
    @Mapping(target = "mfaChallengeToken", ignore = true)
    AuthResponse toAuthResponse(UserEntity user, String accessToken, String refreshToken, long expiresIn);
}
