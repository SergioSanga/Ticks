package com.ticks.auth.command;

import com.ticks.auth.service.AuthService;

public record LogoutCommand(AuthService authService, String refreshToken) implements Command<Void> {
    @Override
    public Void execute() {
        authService.logout(refreshToken);
        return null;
    }
}
