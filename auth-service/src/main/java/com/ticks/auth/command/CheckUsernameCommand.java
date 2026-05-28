package com.ticks.auth.command;

import com.ticks.auth.dto.response.UsernameAvailabilityResponse;
import com.ticks.auth.service.UserService;

public record CheckUsernameCommand(UserService userService, String username) implements Command<UsernameAvailabilityResponse> {
    @Override
    public UsernameAvailabilityResponse execute() {
        return userService.isUsernameAvailable(username);
    }
}
