package com.ticks.auth.command;

import com.ticks.auth.dto.request.ResetPasswordRequest;
import com.ticks.auth.service.PasswordResetService;

public record ResetPasswordCommand(PasswordResetService service, ResetPasswordRequest request) implements Command<Void> {

    @Override
    public Void execute() {
        service.resetPassword(request.challengeToken(), request.newPassword());
        return null;
    }
}
