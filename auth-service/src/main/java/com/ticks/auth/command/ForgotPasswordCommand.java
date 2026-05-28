package com.ticks.auth.command;

import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.service.PasswordResetService;

public record ForgotPasswordCommand(PasswordResetService service, ForgotPasswordRequest request) implements Command<Void> {

    @Override
    public Void execute() {
        service.requestReset(request.email());
        return null;
    }
}
