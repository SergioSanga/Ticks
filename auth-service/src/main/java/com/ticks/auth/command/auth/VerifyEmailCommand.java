package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.VerifyEmailRequest;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class VerifyEmailCommand extends CommandExecutor<VerifyEmailRequest, Void> {

    private final UserService userService;

    public VerifyEmailCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected Void onExecute(VerifyEmailRequest request) {
        userService.verifyEmail(request.token());
        return null;
    }
}
