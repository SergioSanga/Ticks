package com.ticks.auth.command.auth;

import com.ticks.auth.command.AbstractCommand;
import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.service.PasswordResetService;
import org.springframework.stereotype.Service;

@Service
public final class ForgotPasswordCommand extends AbstractCommand<ForgotPasswordRequest, ResetChallengeResponse> {

    private final PasswordResetService passwordResetService;

    public ForgotPasswordCommand(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @Override
    protected ResetChallengeResponse onExecute(ForgotPasswordRequest request) {
        return passwordResetService.createChallenge(request.email());
    }
}
