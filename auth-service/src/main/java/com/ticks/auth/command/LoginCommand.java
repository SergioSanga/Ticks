package com.ticks.auth.command;

import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;

public record LoginCommand(AuthService authService, LoginRequest request) implements Command<AuthResponse> {
    @Override
    public AuthResponse execute() {
        return authService.login(request);
    }
}
