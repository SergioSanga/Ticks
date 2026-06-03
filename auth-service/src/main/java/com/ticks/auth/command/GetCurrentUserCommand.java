package com.ticks.auth.command;

import com.ticks.auth.dto.response.UserResponse;

import java.util.UUID;

public record GetCurrentUserCommand(UUID userId) implements Command<UserResponse> { }
