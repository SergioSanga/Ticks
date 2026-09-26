package com.ticks.auth.service.impl;

import com.ticks.auth.config.MfaProperties;
import com.ticks.auth.config.PasswordResetProperties;
import com.ticks.auth.config.EmailVerificationProperties;
import com.ticks.auth.exception.EmailException;
import com.ticks.auth.i18n.MessageManager;
import com.ticks.auth.service.EmailService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);
    private static final String ERROR_EMAIL_SEND_FAILED = "error.email.send_failed";
    private static final String EMAIL_RESET_SUBJECT = "email.reset.subject";
    private static final String EMAIL_RESET_BODY = "email.reset.body";
    private static final String EMAIL_MFA_SUBJECT = "email.mfa.subject";
    private static final String EMAIL_MFA_BODY = "email.mfa.body";
    private static final String EMAIL_VERIFY_SUBJECT = "email.verify.subject";
    private static final String EMAIL_VERIFY_BODY = "email.verify.body";

    static final int MAX_ATTEMPTS = 3;
    static final long[] BACKOFF_MILLIS = {1_000L, 2_000L, 4_000L};

    private final JavaMailSender mailSender;
    private final MfaProperties mfaProperties;
    private final PasswordResetProperties passwordResetProperties;
    private final MessageManager messageManager;
    private final EmailVerificationProperties emailVerificationProperties;
    private final String from;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            MfaProperties mfaProperties,
            PasswordResetProperties passwordResetProperties,
            MessageManager messageManager,
            EmailVerificationProperties emailVerificationProperties,
            @Value("${SMTP_FROM:${application.email.from:}}") String from
    ) {
        this.mailSender = mailSender;
        this.mfaProperties = mfaProperties;
        this.passwordResetProperties = passwordResetProperties;
        this.messageManager = messageManager;
        this.emailVerificationProperties = emailVerificationProperties;
        this.from = from;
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

    @Override
    public void sendVerificationEmail(String to, String token) {
        String verificationUrl = buildVerificationUrl(token);
        sendEmail(
                to,
                EMAIL_VERIFY_SUBJECT,
                EMAIL_VERIFY_BODY,
                new Object[]{verificationUrl, emailVerificationProperties.tokenExpirationMinutes()}
        );
        log.info("Verification email sent to {}", to);
    }

    private String buildVerificationUrl(String token) {
        return UriComponentsBuilder.fromUriString(emailVerificationProperties.frontendUrl())
                .pathSegment("auth", "verify-email")
                .queryParam("token", token)
                .build()
                .encode()
                .toUriString();
    }

    private void sendEmail(String to, String subjectKey, String bodyKey, Object[] bodyArgs) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject(messageManager.getMessage(subjectKey));
        message.setText(messageManager.getMessage(bodyKey, bodyArgs));
        if (StringUtils.hasText(from)) {
            message.setFrom(from);
        }

        RuntimeException lastFailure = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                mailSender.send(message);
                return;
            } catch (MailException e) {
                lastFailure = e;
                log.warn("Email delivery to {} failed on attempt {}/{}: {}", to, attempt, MAX_ATTEMPTS, e.getMessage());
                if (attempt < MAX_ATTEMPTS && !backoff(attempt)) {
                    break;
                }
            }
        }
        log.error("Failed to send email to {} after {} attempts", to, MAX_ATTEMPTS, lastFailure);
        throw new EmailException(ERROR_EMAIL_SEND_FAILED, lastFailure);
    }

    private boolean backoff(int attempt) {
        try {
            Thread.sleep(BACKOFF_MILLIS[attempt - 1]);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
