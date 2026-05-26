package com.ticks.auth.command;

import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import java.util.UUID;

public record GetCurrentUserCommand(UserService userService, UUID userId) implements Command<UserResponse> {
    @Override
    public UserResponse execute() {
        return userService.getUserById(userId);
    }
}
