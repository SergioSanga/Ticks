package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.ResetPasswordRequest;
import com.ticks.auth.service.PasswordResetService;
import org.springframework.stereotype.Service;

@Service
public final class ResetPasswordCommand extends CommandExecutor<ResetPasswordRequest, Void> {

    private final PasswordResetService passwordResetService;

    public ResetPasswordCommand(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @Override
    protected Void onExecute(ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.challengeToken(), request.newPassword());
        return null;
    }
}
