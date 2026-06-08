package com.ticks.auth.command.auth;

import com.ticks.auth.dto.request.VerifyResetCodeRequest;
import com.ticks.auth.service.PasswordResetService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class VerifyResetCodeCommandTest {

    @Mock private PasswordResetService service;

    @Test
    void execute_shouldDelegateToService() {
        VerifyResetCodeRequest request = new VerifyResetCodeRequest("challenge-token", "123456");
        VerifyResetCodeCommand command = new VerifyResetCodeCommand(service);

        command.execute(request);

        verify(service).verifyCode("challenge-token", "123456");
    }
}
