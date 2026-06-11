package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public final class RegisterCommand extends CommandExecutor<RegisterRequest, UserResponse> {

    private final UserService userService;

    public RegisterCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected UserResponse onExecute(RegisterRequest request) {
        return userService.createUser(request);
    }
}
