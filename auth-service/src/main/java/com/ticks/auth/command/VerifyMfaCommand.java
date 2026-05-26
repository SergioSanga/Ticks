package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.service.MfaService;

public record VerifyMfaCommand(MfaService mfaService, String challengeToken, String code) implements Command<MfaVerifyResponse> {
    @Override
    public MfaVerifyResponse execute() {
        return mfaService.verifyCode(challengeToken, code);
    }
}
