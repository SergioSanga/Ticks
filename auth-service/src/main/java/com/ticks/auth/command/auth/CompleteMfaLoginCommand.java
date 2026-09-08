package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.MfaVerifyRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public class CompleteMfaLoginCommand extends CommandExecutor<MfaVerifyRequest, AuthResponse> {
    private final AuthService authService;

    public CompleteMfaLoginCommand(AuthService authService) {
        this.authService = authService;
    }

    @Override
    protected AuthResponse onExecute(MfaVerifyRequest request) {
        return authService.completeMfa(request.challengeToken(), request.code());
    }
}
