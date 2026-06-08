package com.ticks.auth.command.auth;

import com.ticks.auth.dto.request.ForgotPasswordRequest;
import com.ticks.auth.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ForgotPasswordCommandTest {

    @Mock private PasswordResetService service;

    @Test
    void execute_shouldDelegateToService() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("test@test.com");
        ForgotPasswordCommand command = new ForgotPasswordCommand(service);

        command.execute(request);

        verify(service).createChallenge("test@test.com");
    }
}
