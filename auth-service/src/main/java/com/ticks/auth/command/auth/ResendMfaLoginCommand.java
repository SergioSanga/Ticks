package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.MfaLoginChallengeRequest;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Service;

@Service
public class ResendMfaLoginCommand extends CommandExecutor<MfaLoginChallengeRequest, AuthResponse> {
    private final AuthService authService;

    public ResendMfaLoginCommand(AuthService authService) { this.authService = authService; }

    @Override
    protected AuthResponse onExecute(MfaLoginChallengeRequest request) {
        return authService.resendMfa(request.challengeToken());
    }
}
