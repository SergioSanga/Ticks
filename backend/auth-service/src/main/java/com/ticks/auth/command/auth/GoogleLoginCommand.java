package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.GoogleAuthRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public class GoogleLoginCommand extends CommandExecutor<GoogleAuthRequest, AuthResponse> {

    private final AuthService authService;

    public GoogleLoginCommand(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected AuthResponse onExecute(GoogleAuthRequest request) {
        return authService.loginWithGoogle(request);
    }
}
