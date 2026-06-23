package com.ticks.auth.service.impl;

import com.ticks.auth.config.MfaProperties;
import com.ticks.auth.config.PasswordResetProperties;
import com.ticks.auth.exception.EmailException;
import com.ticks.auth.service.EmailService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);
    private static final String ERROR_EMAIL_SEND_FAILED = "error.email.send_failed";
    private static final String EMAIL_RESET_SUBJECT = "email.reset.subject";
    private static final String EMAIL_RESET_BODY = "email.reset.body";
    private static final String EMAIL_MFA_SUBJECT = "email.mfa.subject";
    private static final String EMAIL_MFA_BODY = "email.mfa.body";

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
        sendEmail(
                to,
                EMAIL_RESET_SUBJECT,
                EMAIL_RESET_BODY,
                new Object[]{code, passwordResetProperties.codeExpirationMinutes()}
        );
        log.info("Password reset email sent to {}", to);
    }

    @Override
    public void sendMfaCode(String to, String code) {
        sendEmail(
                to,
                EMAIL_MFA_SUBJECT,
                EMAIL_MFA_BODY,
                new Object[]{code, mfaProperties.codeExpirationMinutes()}
        );
        log.info("MFA code sent to {}", to);
    }

    private void sendEmail(String to, String subjectKey, String bodyKey, Object[] bodyArgs) {
        var locale = LocaleContextHolder.getLocale();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(messageSource.getMessage(subjectKey, null, locale));
        message.setText(messageSource.getMessage(bodyKey, bodyArgs, locale));

        try {
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
            throw new EmailException(ERROR_EMAIL_SEND_FAILED, e);
        }
    }
}
