package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.DisableMfaCommand;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Component;

@Component
public class DisableMfaCommandHandler implements CommandHandler<DisableMfaCommand, Void> {

    private final MfaService mfaService;

    public DisableMfaCommandHandler(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    public Class<DisableMfaCommand> commandType() {
        return DisableMfaCommand.class;
    }

    @Override
    public Void handle(DisableMfaCommand command) {
        mfaService.disableMfa(command.userId());
        return null;
    }
}
