package com.ticks.auth.command;

import com.ticks.auth.dto.request.ChangePasswordRequest;
import com.ticks.auth.service.UserService;
import java.util.UUID;

public record ChangePasswordCommand(UserService userService, UUID userId, ChangePasswordRequest request) implements Command<Void> {
    @Override
    public Void execute() {
        userService.changePassword(userId, request);
        return null;
    }
}
