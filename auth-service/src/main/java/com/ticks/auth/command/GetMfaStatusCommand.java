package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.service.MfaService;
import java.util.UUID;

public record GetMfaStatusCommand(MfaService mfaService, UUID userId) implements Command<MfaStatusResponse> {
    @Override
    public MfaStatusResponse execute() {
        return mfaService.getStatus(userId);
    }
}
