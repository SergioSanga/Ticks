package com.ticks.auth.command;

import com.ticks.auth.dto.response.UsernameAvailabilityResponse;

public record CheckUsernameCommand(String username) implements Command<UsernameAvailabilityResponse> { }
