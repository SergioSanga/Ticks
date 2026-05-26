package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.service.MfaService;
import java.util.UUID;

public record SendMfaCodeCommand(MfaService mfaService, UUID userId) implements Command<MfaSendCodeResponse> {
    @Override
    public MfaSendCodeResponse execute() {
        return mfaService.sendCode(userId);
    }
}
