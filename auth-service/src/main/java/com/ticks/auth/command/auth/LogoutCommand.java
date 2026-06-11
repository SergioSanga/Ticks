package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.LogoutRequest;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public final class LogoutCommand extends CommandExecutor<LogoutRequest, Void> {

    private final AuthService authService;

    public LogoutCommand(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected Void onExecute(LogoutRequest request) {
        authService.logout(request.refreshToken());
        return null;
    }
}
