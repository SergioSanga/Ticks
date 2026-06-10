package com.ticks.auth.command.user;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public final class GetCurrentUserCommand extends CommandExecutor<UUID, UserResponse> {

    private final UserService userService;

    public GetCurrentUserCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected UserResponse onExecute(UUID userId) {
        return userService.getUserById(userId);
    }
}
