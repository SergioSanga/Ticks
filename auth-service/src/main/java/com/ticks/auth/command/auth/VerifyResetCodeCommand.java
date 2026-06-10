package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.VerifyResetCodeRequest;
import com.ticks.auth.service.PasswordResetService;
import org.springframework.stereotype.Service;

@Service
public final class VerifyResetCodeCommand extends CommandExecutor<VerifyResetCodeRequest, Void> {

    private final PasswordResetService passwordResetService;

    public VerifyResetCodeCommand(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @Override
    protected Void onExecute(VerifyResetCodeRequest request) {
        passwordResetService.verifyCode(request.challengeToken(), request.code());
        return null;
    }
}
