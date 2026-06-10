package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.RefreshTokenRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public final class RefreshCommand extends CommandExecutor<RefreshTokenRequest, AuthResponse> {

    private final AuthService authService;

    public RefreshCommand(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected AuthResponse onExecute(RefreshTokenRequest request) {
        return authService.refresh(request.refreshToken());
    }
}
