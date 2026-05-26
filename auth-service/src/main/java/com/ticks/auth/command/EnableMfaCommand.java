package com.ticks.auth.command;

import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.service.MfaService;

public record EnableMfaCommand(MfaService mfaService, User user, String email) implements Command<MfaStatusResponse> {
    @Override
    public MfaStatusResponse execute() {
        return mfaService.enableMfa(user, email);
    }
}
