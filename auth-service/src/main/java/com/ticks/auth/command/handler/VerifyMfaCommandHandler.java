package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.VerifyMfaCommand;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Component;

@Component
public class VerifyMfaCommandHandler implements CommandHandler<VerifyMfaCommand, MfaVerifyResponse> {

    private final MfaService mfaService;

    public VerifyMfaCommandHandler(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    public Class<VerifyMfaCommand> commandType() {
        return VerifyMfaCommand.class;
    }

    @Override
    public MfaVerifyResponse handle(VerifyMfaCommand command) {
        return mfaService.verifyCode(command.challengeToken(), command.code());
    }
}
