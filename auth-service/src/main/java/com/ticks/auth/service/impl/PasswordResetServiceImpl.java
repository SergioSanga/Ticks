package com.ticks.auth.service.impl;

import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.entity.User;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.EmailService;
import com.ticks.auth.service.PasswordResetService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    private final Map<String, PendingReset> challenges = new ConcurrentHashMap<>();

    private final int codeLength;
    private final int codeExpirationMinutes;
    private final int maxAttempts;

    public PasswordResetServiceImpl(
            UserRepository userRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder,
            @Value("${application.password-reset.code-length}") int codeLength,
            @Value("${application.password-reset.code-expiration-minutes}") int codeExpirationMinutes,
            @Value("${application.password-reset.max-attempts}") int maxAttempts
    ) {
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.codeLength = codeLength;
        this.codeExpirationMinutes = codeExpirationMinutes;
        this.maxAttempts = maxAttempts;
    }

    @Override
    public ResetChallengeResponse createChallenge(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || Boolean.TRUE.equals(user.getDeleted())) {
            return new ResetChallengeResponse(null);
        }

        String challengeToken = UUID.randomUUID().toString();
        String code = generateCode();

        challenges.put(challengeToken, new PendingReset(email, code, Instant.now()));

        emailService.sendPasswordResetEmail(user.getEmail(), code);
        log.info("Password reset challenge created for user {}", user.getId());

        return new ResetChallengeResponse(challengeToken);
    }

    @Override
    public void verifyCode(String challengeToken, String code) {
        PendingReset challenge = challenges.get(challengeToken);

        if (challenge == null) {
            throw new InvalidTokenException("No reset request found or already used");
        }

        if (challenge.attempts >= maxAttempts) {
            challenges.remove(challengeToken);
            throw new InvalidTokenException("Maximum attempts exceeded");
        }

        if (Instant.now().isAfter(challenge.createdAt.plusSeconds(codeExpirationMinutes * 60L))) {
            challenges.remove(challengeToken);
            throw new InvalidTokenException("Code has expired");
        }

        challenge.attempts++;

        if (!challenge.code.equals(code)) {
            throw new InvalidTokenException("Invalid verification code");
        }

        challenge.verified = true;
        log.info("Password reset code verified for email {}", challenge.email);
    }

    @Transactional
    @Override
    public void resetPassword(String challengeToken, String newPassword) {
        PendingReset challenge = challenges.get(challengeToken);

        if (challenge == null) {
            throw new InvalidTokenException("No reset request found or already used");
        }

        if (!challenge.verified) {
            throw new InvalidTokenException("Verification code has not been verified");
        }

        if (Instant.now().isAfter(challenge.createdAt.plusSeconds(codeExpirationMinutes * 60L))) {
            challenges.remove(challengeToken);
            throw new InvalidTokenException("Code has expired");
        }

        User user = userRepository.findByEmail(challenge.email)
                .orElseThrow(() -> new InvalidTokenException("User not found"));

        if (Boolean.TRUE.equals(user.getDeleted())) {
            challenges.remove(challengeToken);
            throw new InvalidTokenException("User account is no longer active");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        challenges.remove(challengeToken);
        log.info("Password reset successfully for user {}", user.getId());
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(codeLength);
        for (int i = 0; i < codeLength; i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }

    private static class PendingReset {
        final String email;
        final String code;
        final Instant createdAt;
        boolean verified = false;
        int attempts = 0;

        PendingReset(String email, String code, Instant createdAt) {
            this.email = email;
            this.code = code;
            this.createdAt = createdAt;
        }
    }
}
