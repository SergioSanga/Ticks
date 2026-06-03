package com.ticks.auth.command;

import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;

public record LoginCommand(LoginRequest request) implements Command<AuthResponse> { }
