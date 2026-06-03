package com.ticks.auth.command.handler;

import com.ticks.auth.command.ChangePasswordCommand;
import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class ChangePasswordCommandHandler implements CommandHandler<ChangePasswordCommand, Void> {

    private final UserService userService;

    public ChangePasswordCommandHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Class<ChangePasswordCommand> commandType() {
        return ChangePasswordCommand.class;
    }

    @Override
    public Void handle(ChangePasswordCommand command) {
        userService.changePassword(command.userId(), command.request());
        return null;
    }
}
