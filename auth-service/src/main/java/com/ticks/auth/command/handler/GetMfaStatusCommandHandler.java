package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.GetMfaStatusCommand;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Component;

@Component
public class GetMfaStatusCommandHandler implements CommandHandler<GetMfaStatusCommand, MfaStatusResponse> {

    private final MfaService mfaService;

    public GetMfaStatusCommandHandler(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    public Class<GetMfaStatusCommand> commandType() {
        return GetMfaStatusCommand.class;
    }

    @Override
    public MfaStatusResponse handle(GetMfaStatusCommand command) {
        return mfaService.getStatus(command.userId());
    }
}
