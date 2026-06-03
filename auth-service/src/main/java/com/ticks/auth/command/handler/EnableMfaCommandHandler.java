package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.EnableMfaCommand;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Component;

@Component
public class EnableMfaCommandHandler implements CommandHandler<EnableMfaCommand, MfaStatusResponse> {

    private final MfaService mfaService;

    public EnableMfaCommandHandler(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    public Class<EnableMfaCommand> commandType() {
        return EnableMfaCommand.class;
    }

    @Override
    public MfaStatusResponse handle(EnableMfaCommand command) {
        return mfaService.enableMfa(command.user(), command.email());
    }
}
