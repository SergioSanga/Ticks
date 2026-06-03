package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.ForgotPasswordCommand;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.service.PasswordResetService;
import org.springframework.stereotype.Component;

@Component
public class ForgotPasswordCommandHandler implements CommandHandler<ForgotPasswordCommand, ResetChallengeResponse> {

    private final PasswordResetService passwordResetService;

    public ForgotPasswordCommandHandler(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @Override
    public Class<ForgotPasswordCommand> commandType() {
        return ForgotPasswordCommand.class;
    }

    @Override
    public ResetChallengeResponse handle(ForgotPasswordCommand command) {
        return passwordResetService.createChallenge(command.request().email());
    }
}
