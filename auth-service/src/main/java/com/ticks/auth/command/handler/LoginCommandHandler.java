package com.ticks.auth.command.handler;

import com.ticks.auth.command.CommandHandler;
import com.ticks.auth.command.LoginCommand;
import com.ticks.auth.dto.response.AuthResponse;
import com.ticks.auth.service.AuthService;
import org.springframework.stereotype.Component;

@Component
public class LoginCommandHandler implements CommandHandler<LoginCommand, AuthResponse> {

    private final AuthService authService;

    public LoginCommandHandler(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public Class<LoginCommand> commandType() {
        return LoginCommand.class;
    }

    @Override
    public AuthResponse handle(LoginCommand command) {
        return authService.login(command.request());
    }
}
