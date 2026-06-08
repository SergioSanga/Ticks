package com.ticks.auth.command.mfa;

import com.ticks.auth.command.AbstractCommand;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public final class GetMfaStatusCommand extends AbstractCommand<UUID, MfaStatusResponse> {

    private final MfaService mfaService;

    public GetMfaStatusCommand(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    protected MfaStatusResponse onExecute(UUID userId) {
        return mfaService.getStatus(userId);
    }
}
