package com.ticks.auth.service;

import com.ticks.auth.config.EmailVerificationProperties;
import com.ticks.auth.config.MfaProperties;
import com.ticks.auth.config.PasswordResetProperties;
import com.ticks.auth.i18n.MessageManager;
import com.ticks.auth.service.impl.EmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private MessageManager messageManager;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailServiceImpl(
                mailSender,
                new MfaProperties(6, 5, 3, 60),
                new PasswordResetProperties(6, 10, 3),
                messageManager,
                new EmailVerificationProperties("http://localhost:4200", 10, 60));
    }

    @Test
    void sendsFrontendVerificationLinkInsteadOfRawToken() {
        when(messageManager.getMessage("email.verify.subject")).thenReturn("Verify your email");
        when(messageManager.getMessage(eq("email.verify.body"), any(Object[].class)))
                .thenAnswer(invocation -> "Link: " + invocation.getArgument(1)
                        + ", expires: " + invocation.getArgument(2));

        emailService.sendVerificationEmail("user@test.com", "header.payload.signature");

        ArgumentCaptor<SimpleMailMessage> messageCaptor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getText())
                .contains("http://localhost:4200/auth/verify-email?token=")
                .contains("header.payload.signature")
                .contains("expires: 10");
    }
}
