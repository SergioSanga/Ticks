package com.ticks.auth.command.user;

import com.ticks.auth.command.AbstractCommand;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public final class DeleteUserCommand extends AbstractCommand<UUID, Void> {

    private final UserService userService;

    public DeleteUserCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected Void onExecute(UUID userId) {
        userService.softDeleteUser(userId);
        return null;
    }
}
