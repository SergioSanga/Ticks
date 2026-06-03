package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.UpdateUsernameCommand;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Component;

@Component
public class UpdateUsernameCommandHandler implements CommandHandler<UpdateUsernameCommand, UserResponse> {

    private final UserService userService;

    public UpdateUsernameCommandHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Class<UpdateUsernameCommand> commandType() {
        return UpdateUsernameCommand.class;
    }

    @Override
    public UserResponse handle(UpdateUsernameCommand command) {
        return userService.updateUsername(command.userId(), command.request());
    }
}
