package com.ticks.auth.command;

import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;

public record RegisterCommand(UserService userService, RegisterRequest request) implements Command<UserResponse> {
    @Override
    public UserResponse execute() {
        return userService.createUser(request);
    }
}
