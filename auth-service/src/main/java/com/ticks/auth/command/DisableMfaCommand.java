package com.ticks.auth.command;

import com.ticks.auth.service.MfaService;
import java.util.UUID;

public record DisableMfaCommand(MfaService mfaService, UUID userId) implements Command<Void> {
    @Override
    public Void execute() {
        mfaService.disableMfa(userId);
        return null;
    }
}
