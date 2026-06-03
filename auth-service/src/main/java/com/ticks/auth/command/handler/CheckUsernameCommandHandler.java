package com.ticks.auth.command.handler;

import com.ticks.auth.command.CheckUsernameCommand;
import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class CheckUsernameCommandHandler implements CommandHandler<CheckUsernameCommand, UsernameAvailabilityResponse> {

    private final UserService userService;

    public CheckUsernameCommandHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Class<CheckUsernameCommand> commandType() {
        return CheckUsernameCommand.class;
    }

    @Override
    public UsernameAvailabilityResponse handle(CheckUsernameCommand command) {
        return userService.isUsernameAvailable(command.username());
    }
}
