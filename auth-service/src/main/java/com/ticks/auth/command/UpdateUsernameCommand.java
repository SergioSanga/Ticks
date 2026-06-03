package com.ticks.auth.command;

import com.ticks.auth.dto.request.UpdateUsernameRequest;
import com.ticks.auth.dto.response.UserResponse;

import java.util.UUID;

public record UpdateUsernameCommand(UUID userId, UpdateUsernameRequest request) implements Command<UserResponse> { }
