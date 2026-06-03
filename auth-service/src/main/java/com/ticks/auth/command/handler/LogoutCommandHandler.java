package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.LogoutCommand;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Component;

@Component
public class LogoutCommandHandler implements CommandHandler<LogoutCommand, Void> {

    private final AuthService authService;

    public LogoutCommandHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public Class<LogoutCommand> commandType() {
        return LogoutCommand.class;
    }

    @Override
    public Void handle(LogoutCommand command) {
        authService.logout(command.refreshToken());
        return null;
    }
}
