package com.ticks.auth.command.user;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public final class CheckUsernameCommand extends CommandExecutor<String, UsernameAvailabilityResponse> {

    private final UserService userService;

    public CheckUsernameCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected UsernameAvailabilityResponse onExecute(String username) {
        return userService.isUsernameAvailable(username);
    }
}
