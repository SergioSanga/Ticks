package com.ticks.auth.mapper;

import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.entity.User;

import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    UserResponse toResponse(User user);
}
