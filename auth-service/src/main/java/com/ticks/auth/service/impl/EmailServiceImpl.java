package com.ticks.auth.service.impl;

import com.ticks.auth.exception.EmailException;
import com.ticks.auth.service.EmailService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailServiceImpl.class);

    private final JavaMailSender mailSender;
    private final int codeExpirationMinutes;
    private final int resetCodeExpirationMinutes;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            @Value("${application.mfa.code-expiration-minutes}") int codeExpirationMinutes,
            @Value("${application.password-reset.code-expiration-minutes}") int resetCodeExpirationMinutes
    ) {
        this.mailSender = mailSender;
        this.codeExpirationMinutes = codeExpirationMinutes;
        this.resetCodeExpirationMinutes = resetCodeExpirationMinutes;
    }

    @Override
    public void sendPasswordResetEmail(String to, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Reset your Ticks password");
        message.setText("You have requested to reset your password.\n\n"
                + "Your verification code is: " + code + "\n\n"
                + "This code will expire in " + resetCodeExpirationMinutes + " minutes."
                + "\nIf you did not request this, please ignore this email.");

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
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Your Ticks verification code");
        message.setText("Your verification code is: " + code
                + "\n\nThis code will expire in " + codeExpirationMinutes + " minutes."
                + "\nIf you did not request this code, please ignore this email.");

        try {
            mailSender.send(message);
            log.info("MFA code sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send MFA code to {}: {}", to, e.getMessage());
            throw new EmailException("Failed to send verification email to " + to, e);
        }
    }
}
