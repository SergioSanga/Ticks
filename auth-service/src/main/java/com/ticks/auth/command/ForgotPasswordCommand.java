package com.ticks.auth.command;

import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.service.PasswordResetService;

public record ForgotPasswordCommand(PasswordResetService service, ForgotPasswordRequest request) implements Command<ResetChallengeResponse> {

    @Override
    public ResetChallengeResponse execute() {
        return service.createChallenge(request.email());
    }
}
