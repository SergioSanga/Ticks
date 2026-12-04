package com.ticks.auth.service.impl;

import com.ticks.auth.config.PasswordResetProperties;
import com.ticks.auth.dto.response.ResetChallengeResponse;
import com.ticks.auth.entity.PasswordResetTokenEntity;
import com.ticks.auth.entity.RefreshTokenEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.exception.InvalidTokenException;
import com.ticks.auth.repository.PasswordResetTokenRepository;
import com.ticks.auth.repository.RefreshTokenRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.EmailService;
import com.ticks.auth.service.PasswordResetService;
import com.ticks.auth.service.MfaService;
import com.ticks.auth.util.AfterCommit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetProperties properties;
    private final RefreshTokenRepository refreshTokenRepository;
    private final MfaService mfaService;

    public PasswordResetServiceImpl(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder,
            PasswordResetProperties properties,
            RefreshTokenRepository refreshTokenRepository,
            MfaService mfaService
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.refreshTokenRepository = refreshTokenRepository;
        this.mfaService = mfaService;
    }

    @Override
    @Transactional
    public ResetChallengeResponse createChallenge(String email) {
        UserEntity user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            return new ResetChallengeResponse(UUID.randomUUID().toString());
        }

        invalidatePreviousTokens(user.getId());

        String challengeToken = UUID.randomUUID().toString();
        String code = generateCode();

        PasswordResetTokenEntity entity = new PasswordResetTokenEntity(
                user.getId(), challengeToken,
                LocalDateTime.now().plusMinutes(properties.codeExpirationMinutes())
        );
        entity.setCodeHash(passwordEncoder.encode(code));
        tokenRepository.save(entity);

        AfterCommit.run(() -> emailService.sendPasswordResetEmail(user.getEmail(), code));
        log.info("Password reset challenge created for user {}", user.getId());

        return new ResetChallengeResponse(challengeToken);
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public void verifyCode(String challengeToken, String code) {
        PasswordResetTokenEntity entity = tokenRepository.findByToken(challengeToken)
                .orElseThrow(() -> new InvalidTokenException("error.reset.not_found"));

        if (entity.isUsed()) {
            throw new InvalidTokenException("error.reset.already_used");
        }

        if (entity.isExpired()) {
            tokenRepository.delete(entity);
            throw new InvalidTokenException("error.reset.code_expired");
        }

        if (entity.getAttempts() >= properties.maxAttempts()) {
            tokenRepository.delete(entity);
            throw new InvalidTokenException("error.reset.max_attempts");
        }

        entity.incrementAttempts();

        if (!passwordEncoder.matches(code, entity.getCodeHash())) {
            tokenRepository.save(entity);
            throw new InvalidTokenException("error.reset.invalid_code");
        }

        entity.markVerified();
        tokenRepository.save(entity);
        log.info("Password reset code verified for user {}", entity.getUserId());
    }

    @Override
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public void resetPassword(String challengeToken, String newPassword) {
        PasswordResetTokenEntity entity = tokenRepository.findByToken(challengeToken)
                .orElseThrow(() -> new InvalidTokenException("error.reset.not_found"));

        if (!entity.isVerified()) {
            throw new InvalidTokenException("error.reset.not_verified");
        }

        if (entity.isUsed()) {
            throw new InvalidTokenException("error.reset.already_used");
        }

        if (entity.isExpired()) {
            tokenRepository.delete(entity);
            throw new InvalidTokenException("error.reset.code_expired");
        }

        UserEntity user = userRepository.findById(entity.getUserId())
                .orElseThrow(() -> new InvalidTokenException("error.user.not_found"));

        user.changePassword(passwordEncoder.encode(newPassword));
        user.resetFailedLoginAttempts();
        userRepository.save(user);

        mfaService.invalidateChallenges(user.getId());

        var sessions = refreshTokenRepository.findByUserIdAndRevokedFalse(user.getId());
        sessions.forEach(RefreshTokenEntity::revoke);
        refreshTokenRepository.saveAll(sessions);

        entity.markUsed();
        tokenRepository.save(entity);
        log.info("Password reset successfully for user {}", user.getId());
    }

    private void invalidatePreviousTokens(UUID userId) {
        tokenRepository.findByUserIdAndUsedFalse(userId)
                .forEach(PasswordResetTokenEntity::markUsed);
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(properties.codeLength());
        for (int i = 0; i < properties.codeLength(); i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }
}
