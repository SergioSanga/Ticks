package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.ResetPasswordCommand;
import com.ticks.auth.service.PasswordResetService;
import org.springframework.stereotype.Component;

@Component
public class ResetPasswordCommandHandler implements CommandHandler<ResetPasswordCommand, Void> {

    private final PasswordResetService passwordResetService;

    public ResetPasswordCommandHandler(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @Override
    public Class<ResetPasswordCommand> commandType() {
        return ResetPasswordCommand.class;
    }

    @Override
    public Void handle(ResetPasswordCommand command) {
        passwordResetService.resetPassword(command.request().challengeToken(), command.request().newPassword());
        return null;
    }
}
