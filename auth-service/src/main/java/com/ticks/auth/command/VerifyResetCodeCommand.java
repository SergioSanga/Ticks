package com.ticks.auth.command;

import com.ticks.auth.dto.request.VerifyResetCodeRequest;
import com.ticks.auth.service.PasswordResetService;

public record VerifyResetCodeCommand(PasswordResetService service, VerifyResetCodeRequest request) implements Command<Void> {

    @Override
    public Void execute() {
        service.verifyCode(request.challengeToken(), request.code());
        return null;
    }
}
