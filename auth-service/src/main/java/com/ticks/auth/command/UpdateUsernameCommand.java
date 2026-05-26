package com.ticks.auth.command;

import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import java.util.UUID;

public record UpdateUsernameCommand(UserService userService, UUID userId, UpdateUsernameRequest request) implements Command<UserResponse> {
    @Override
    public UserResponse execute() {
        return userService.updateUsername(userId, request);
    }
}
