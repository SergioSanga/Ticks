package com.ticks.auth.service;

public interface EmailService {

    void sendPasswordResetEmail(String to, String code);

    void sendMfaCode(String to, String code);

    void sendVerificationEmail(String to, String token);
}
