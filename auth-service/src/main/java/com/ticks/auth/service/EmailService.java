package com.ticks.auth.service;

import com.ticks.auth.exception.EmailException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final int codeExpirationMinutes;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${application.mfa.code-expiration-minutes}") int codeExpirationMinutes
    ) {
        this.mailSender = mailSender;
        this.codeExpirationMinutes = codeExpirationMinutes;
    }

    public void sendPasswordResetEmail(String to, String token) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(to);
        message.setSubject("Reset your Ticks password");
        message.setText("You have requested to reset your password.\n\n"
                + "Use the following token to reset your password:\n"
                + token + "\n\n"
                + "This token will expire in 1 hour."
                + "\nIf you did not request this, please ignore this email.");

        try {
            mailSender.send(message);
            log.info("Password reset email sent to {}", to);
        } catch (Exception e) {
            log.error("Failed to send password reset email to {}: {}", to, e.getMessage());
            throw new EmailException("Failed to send password reset email to " + to, e);
        }
    }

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
