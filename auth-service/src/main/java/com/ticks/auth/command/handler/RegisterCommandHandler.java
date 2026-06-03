package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.RegisterCommand;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class RegisterCommandHandler implements CommandHandler<RegisterCommand, UserResponse> {

    private final UserService userService;

    public RegisterCommandHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Class<RegisterCommand> commandType() {
        return RegisterCommand.class;
    }

    @Override
    public UserResponse handle(RegisterCommand command) {
        return userService.createUser(command.request());
    }
}
