package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.SendMfaCodeCommand;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.service.MfaService;
import org.springframework.stereotype.Component;

@Component
public class SendMfaCodeCommandHandler implements CommandHandler<SendMfaCodeCommand, MfaSendCodeResponse> {

    private final MfaService mfaService;

    public SendMfaCodeCommandHandler(MfaService mfaService) {
        this.mfaService = mfaService;
    }

    @Override
    public Class<SendMfaCodeCommand> commandType() {
        return SendMfaCodeCommand.class;
    }

    @Override
    public MfaSendCodeResponse handle(SendMfaCodeCommand command) {
        return mfaService.sendCode(command.userId());
    }
}
