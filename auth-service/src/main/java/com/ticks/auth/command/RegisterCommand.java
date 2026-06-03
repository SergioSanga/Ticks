package com.ticks.auth.command;

import com.ticks.auth.dto.request.RegisterRequest;
import com.ticks.auth.dto.response.UserResponse;

public record RegisterCommand(RegisterRequest request) implements Command<UserResponse> { }
