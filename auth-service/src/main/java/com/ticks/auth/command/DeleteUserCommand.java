package com.ticks.auth.command;

import com.ticks.auth.service.UserService;
import java.util.UUID;

public record DeleteUserCommand(UserService userService, UUID userId) implements Command<Void> {
    @Override
    public Void execute() {
        userService.softDeleteUser(userId);
        return null;
    }
}
