package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.VerifyResetCodeCommand;
import com.ticks.auth.service.PasswordResetService;
import org.springframework.stereotype.Component;

@Component
public class VerifyResetCodeCommandHandler implements CommandHandler<VerifyResetCodeCommand, Void> {

    private final PasswordResetService passwordResetService;

    public VerifyResetCodeCommandHandler(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @Override
    public Class<VerifyResetCodeCommand> commandType() {
        return VerifyResetCodeCommand.class;
    }

    @Override
    public Void handle(VerifyResetCodeCommand command) {
        passwordResetService.verifyCode(command.request().challengeToken(), command.request().code());
        return null;
    }
}
