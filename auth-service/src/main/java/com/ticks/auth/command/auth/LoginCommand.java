package com.ticks.auth.command.auth;

import com.ticks.auth.command.AbstractCommand;
import com.ticks.auth.dto.request.LoginRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public final class LoginCommand extends AbstractCommand<LoginRequest, AuthResponse> {

    private final AuthService authService;

    public LoginCommand(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected AuthResponse onExecute(LoginRequest request) {
        return authService.login(request);
    }
}
