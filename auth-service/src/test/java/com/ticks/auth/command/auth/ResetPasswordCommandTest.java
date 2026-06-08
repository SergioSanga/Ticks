package com.ticks.auth.command.auth;

import com.ticks.auth.dto.request.ResetPasswordRequest;
import com.ticks.auth.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ResetPasswordCommandTest {

    @Mock private PasswordResetService service;

    @Test
    void execute_shouldDelegateToService() {
        ResetPasswordRequest request = new ResetPasswordRequest("challenge-token", "newPass1234");
        ResetPasswordCommand command = new ResetPasswordCommand(service);

        command.execute(request);

        verify(service).resetPassword("challenge-token", "newPass1234");
    }
}
