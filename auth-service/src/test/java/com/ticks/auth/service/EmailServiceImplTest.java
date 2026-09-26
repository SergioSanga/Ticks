package com.ticks.auth.service;

import com.ticks.auth.config.EmailVerificationProperties;
import com.ticks.auth.config.MfaProperties;
import com.ticks.auth.config.PasswordResetProperties;
import com.ticks.auth.exception.EmailException;
import com.ticks.auth.i18n.MessageManager;
import com.ticks.auth.service.impl.EmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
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
                new EmailVerificationProperties("http://localhost:4200", 10, 60),
                "no-reply@example.com");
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
        assertThat(messageCaptor.getValue().getFrom()).isEqualTo("no-reply@example.com");
    }

    @Test
    void omitsFromHeaderWhenNotConfigured() {
        EmailService withoutFrom = new EmailServiceImpl(
                mailSender,
                new MfaProperties(6, 5, 3, 60),
                new PasswordResetProperties(6, 10, 3),
                messageManager,
                new EmailVerificationProperties("http://localhost:4200", 10, 60),
                "");
        when(messageManager.getMessage("email.verify.subject")).thenReturn("Verify your email");
        when(messageManager.getMessage(eq("email.verify.body"), any(Object[].class)))
                .thenReturn("body");

        withoutFrom.sendVerificationEmail("user@test.com", "token");

        ArgumentCaptor<SimpleMailMessage> messageCaptor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        assertThat(messageCaptor.getValue().getFrom()).isNull();
    }

    @Test
    void retriesAfterTransientFailure() {
        stubMfaMessage();
        doThrow(new MailSendException("temporary"))
                .doNothing()
                .when(mailSender).send(any(SimpleMailMessage.class));

        emailService.sendMfaCode("user@test.com", "123456");

        verify(mailSender, times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void throwsEmailExceptionAfterAllAttemptsFail() {
        stubMfaMessage();
        doThrow(new MailSendException("smtp down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertThatThrownBy(() -> emailService.sendMfaCode("user@test.com", "123456"))
                .isInstanceOf(EmailException.class)
                .hasFieldOrPropertyWithValue("message", "error.email.send_failed");

        verify(mailSender, times(3)).send(any(SimpleMailMessage.class));
    }

    private void stubMfaMessage() {
        when(messageManager.getMessage("email.mfa.subject")).thenReturn("MFA code");
        when(messageManager.getMessage(eq("email.mfa.body"), any(Object[].class)))
                .thenReturn("Your code is");
    }
}
