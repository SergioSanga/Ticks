package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.GetCurrentUserCommand;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class GetCurrentUserCommandHandler implements CommandHandler<GetCurrentUserCommand, UserResponse> {

    private final UserService userService;

    public GetCurrentUserCommandHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Class<GetCurrentUserCommand> commandType() {
        return GetCurrentUserCommand.class;
    }

    @Override
    public UserResponse handle(GetCurrentUserCommand command) {
        return userService.getUserById(command.userId());
    }
}
