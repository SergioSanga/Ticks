package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.RefreshCommand;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Component;

@Component
public class RefreshCommandHandler implements CommandHandler<RefreshCommand, AuthResponse> {

    private final AuthService authService;

    public RefreshCommandHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public Class<RefreshCommand> commandType() {
        return RefreshCommand.class;
    }

    @Override
    public AuthResponse handle(RefreshCommand command) {
        return authService.refresh(command.refreshToken());
    }
}
