package com.ticks.auth.service.impl;

import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.EmailService;
import com.ticks.auth.service.PasswordResetService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ticks.auth.config.PasswordResetProperties;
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

    private final PasswordResetProperties properties;

    public PasswordResetServiceImpl(
            UserRepository userRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder,
            PasswordResetProperties properties
    ) {
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public ResetChallengeResponse createChallenge(String email) {
        UserEntity user =userRepository.findByEmail(email).orElse(null);
        if (user == null) {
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
            throw new InvalidTokenException("error.reset.not_found");
        }

        if (challenge.attempts >= properties.maxAttempts()) {
            challenges.remove(challengeToken);
            throw new InvalidTokenException("error.reset.max_attempts");
        }

        if (Instant.now().isAfter(challenge.createdAt.plusSeconds(properties.codeExpirationMinutes() * 60L))) {
            challenges.remove(challengeToken);
            throw new InvalidTokenException("error.reset.code_expired");
        }

        challenge.attempts++;

        if (!challenge.code.equals(code)) {
            throw new InvalidTokenException("error.reset.invalid_code");
        }

        challenge.verified = true;
        log.info("Password reset code verified for email {}", challenge.email);
    }

    @Transactional
    @Override
    public void resetPassword(String challengeToken, String newPassword) {
        PendingReset challenge = challenges.get(challengeToken);

        if (challenge == null) {
            throw new InvalidTokenException("error.reset.not_found");
        }

        if (!challenge.verified) {
            throw new InvalidTokenException("error.reset.not_verified");
        }

        if (Instant.now().isAfter(challenge.createdAt.plusSeconds(properties.codeExpirationMinutes() * 60L))) {
            challenges.remove(challengeToken);
            throw new InvalidTokenException("error.reset.code_expired");
        }

        UserEntity user =userRepository.findByEmail(challenge.email)
                .orElseThrow(() -> new InvalidTokenException("error.user.not_found"));

        user.changePassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        challenges.remove(challengeToken);
        log.info("Password reset successfully for user {}", user.getId());
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(properties.codeLength());
        for (int i = 0; i < properties.codeLength(); i++) {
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
