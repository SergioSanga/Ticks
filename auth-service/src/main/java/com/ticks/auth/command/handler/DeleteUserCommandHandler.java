package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.DeleteUserCommand;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class DeleteUserCommandHandler implements CommandHandler<DeleteUserCommand, Void> {

    private final UserService userService;

    public DeleteUserCommandHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Class<DeleteUserCommand> commandType() {
        return DeleteUserCommand.class;
    }

    @Override
    public Void handle(DeleteUserCommand command) {
        userService.softDeleteUser(command.userId());
        return null;
    }
}
