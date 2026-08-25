package com.ticks.auth.command.auth;

import com.ticks.auth.command.CommandExecutor;
import com.ticks.auth.dto.request.ResendVerificationRequest;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public class ResendVerificationCommand extends CommandExecutor<ResendVerificationRequest, Void> {

    private final UserService userService;

    public ResendVerificationCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected Void onExecute(ResendVerificationRequest request) {
        userService.resendVerification(request.email());
        return null;
    }
}
