package com.ticks.auth.command;

import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;

public record RefreshCommand(AuthService authService, String refreshToken) implements Command<AuthResponse> {
    @Override
    public AuthResponse execute() {
        return authService.refresh(refreshToken);
    }
}
