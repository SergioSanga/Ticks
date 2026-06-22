package com.ticks.auth.service.impl;

import com.ticks.auth.exception.EmailException;
import com.ticks.auth.service.EmailService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ticks.auth.config.MfaProperties;
import com.ticks.auth.config.PasswordResetProperties;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final MfaProperties mfaProperties;
    private final PasswordResetProperties passwordResetProperties;
    private final MessageSource messageSource;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            MfaProperties mfaProperties,
            PasswordResetProperties passwordResetProperties,
            MessageSource messageSource
    ) {
        this.mailSender = mailSender;
        this.mfaProperties = mfaProperties;
        this.passwordResetProperties = passwordResetProperties;
        this.messageSource = messageSource;
    }

    @Override
    public void sendPasswordResetEmail(String to, String code) {
        var locale = LocaleContextHolder.getLocale();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(messageSource.getMessage("email.reset.subject", null, locale));
        message.setText(messageSource.getMessage("email.reset.body",
                new Object[]{code, passwordResetProperties.codeExpirationMinutes()}, locale));

        try {
            mailSender.send(message);
            log.info("Password reset email sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send password reset email to {}: {}", to, e.getMessage());
            throw new EmailException("Failed to send password reset email to " + to, e);
        }
    }

    @Override
    public void sendMfaCode(String to, String code) {
        var locale = LocaleContextHolder.getLocale();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(messageSource.getMessage("email.mfa.subject", null, locale));
        message.setText(messageSource.getMessage("email.mfa.body",
                new Object[]{code, mfaProperties.codeExpirationMinutes()}, locale));

        try {
            mailSender.send(message);
            log.info("MFA code sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send MFA code to {}: {}", to, e.getMessage());
            throw new EmailException("Failed to send verification email to " + to, e);
        }
    }
}
