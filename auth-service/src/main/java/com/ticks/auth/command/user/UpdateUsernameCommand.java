package com.ticks.auth.command.user;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.command.input.UpdateUsernameInput;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public final class UpdateUsernameCommand extends CommandExecutor<UpdateUsernameInput, UserResponse> {

    private final UserService userService;

    public UpdateUsernameCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected UserResponse onExecute(UpdateUsernameInput input) {
        return userService.updateUsername(input.userId(), input.request());
    }
}
