package com.ticks.auth.command.user;

import com.ticks.auth.command.AbstractCommand;
import com.ticks.auth.command.input.ChangePasswordInput;
import com.ticks.auth.service.UserService;
import org.springframework.stereotype.Service;

@Service
public final class ChangePasswordCommand extends AbstractCommand<ChangePasswordInput, Void> {

    private final UserService userService;

    public ChangePasswordCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected Void onExecute(ChangePasswordInput input) {
        userService.changePassword(input.userId(), input.request());
        return null;
    }
}
