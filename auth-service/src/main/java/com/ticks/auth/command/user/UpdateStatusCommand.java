package com.ticks.auth.command.user;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.command.input.UpdateStatusInput;
import com.ticks.auth.dto.response.UserResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class UpdateStatusCommand extends CommandExecutor<UpdateStatusInput, UserResponse> {

    private final UserService userService;

    public UpdateStatusCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected UserResponse onExecute(UpdateStatusInput input) {
        return userService.updateStatus(input.userId(), input.request().status());
    }
}
