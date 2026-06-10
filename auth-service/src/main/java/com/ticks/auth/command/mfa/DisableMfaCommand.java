package com.ticks.auth.command.mfa;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public final class DisableMfaCommand extends CommandExecutor<UUID, Void> {

    private final MfaService mfaService;

    public DisableMfaCommand(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    protected Void onExecute(UUID userId) {
        mfaService.disableMfa(userId);
        return null;
    }
}
