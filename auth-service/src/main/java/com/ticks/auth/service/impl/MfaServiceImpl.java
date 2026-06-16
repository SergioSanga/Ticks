package com.ticks.auth.service.impl;

import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.entity.MfaSettingEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.exception.MfaException;
import com.ticks.auth.exception.UserNotFoundException;
import com.ticks.auth.mapper.MfaMapper;
import com.ticks.auth.repository.MfaSettingRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.EmailService;
import com.ticks.auth.service.MfaService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MfaServiceImpl implements MfaService {

    private static final Logger log = LoggerFactory.getLogger(MfaServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MfaSettingRepository mfaSettingRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final MfaMapper mapper;

    private final Map<String, PendingChallenge> challenges = new ConcurrentHashMap<>();

    private final int codeLength;
    private final int codeExpirationMinutes;
    private final int maxAttempts;

    public MfaServiceImpl(
            MfaSettingRepository mfaSettingRepository,
            UserRepository userRepository,
            EmailService emailService,
            MfaMapper mapper,
            @Value("${application.mfa.code-length}") int codeLength,
            @Value("${application.mfa.code-expiration-minutes}") int codeExpirationMinutes,
            @Value("${application.mfa.max-attempts-per-challenge}") int maxAttempts
    ) {
        this.mfaSettingRepository = mfaSettingRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.mapper = mapper;
        this.codeLength = codeLength;
        this.codeExpirationMinutes = codeExpirationMinutes;
        this.maxAttempts = maxAttempts;
    }

    @Transactional(readOnly = true)
    @Override
    public boolean isMfaEnabled(UUID userId) {
        return mfaSettingRepository.existsByUserIdAndEnabledTrue(userId);
    }

    @Transactional
    @Override
    public MfaStatusResponse enableMfa(UUID userId, String userEmail, String emailOverride) {
        MfaSettingEntity setting = mfaSettingRepository.findByUserId(userId)
                .orElseGet(() -> {
                    UserEntity user =userRepository.findById(userId)
                            .orElseThrow(() -> new UserNotFoundException("error.user.not_found"));
                    return new MfaSettingEntity(user);
                });

        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, resolveEmail(userEmail, emailOverride));

        mfaSettingRepository.save(setting);
        log.info("MFA enabled for user {}", userId);

        return mapper.toStatusResponse(setting);
    }

    @Transactional
    @Override
    public void disableMfa(UUID userId) {
        mfaSettingRepository.findByUserId(userId).ifPresent(setting -> {
            setting.disable();
            mfaSettingRepository.save(setting);
            log.info("MFA disabled for user {}", userId);
        });
    }

    @Transactional(readOnly = true)
    @Override
    public MfaStatusResponse getStatus(UUID userId) {
        return mfaSettingRepository.findByUserId(userId)
                .filter(MfaSettingEntity::isEnabled)
                .map(mapper::toStatusResponse)
                .orElseGet(mapper::disabledResponse);
    }

    @Override
    public MfaSendCodeResponse sendCode(UUID userId) {
        UserEntity user =userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("error.user.not_found"));

        MfaSettingEntity setting = mfaSettingRepository.findByUserId(userId)
                .filter(MfaSettingEntity::isEnabled)
                .orElseThrow(() -> new MfaException("error.mfa.not_enabled"));

        String challengeToken = UUID.randomUUID().toString();
        String code = generateCode();

        String email = setting.getEmail() != null ? setting.getEmail() : user.getEmail();
        emailService.sendMfaCode(email, code);

        challenges.put(challengeToken, new PendingChallenge(userId, code, Instant.now()));
        log.info("MFA code sent for user {}", userId);

        return new MfaSendCodeResponse(challengeToken);
    }

    @Override
    public MfaVerifyResponse verifyCode(String challengeToken, String code) {
        PendingChallenge challenge = challenges.get(challengeToken);

        if (challenge == null) {
            return new MfaVerifyResponse(false, null, "error.mfa.no_challenge");
        }

        if (challenge.attempts >= maxAttempts) {
            challenges.remove(challengeToken);
            return new MfaVerifyResponse(false, null, "error.mfa.max_attempts");
        }

        if (Instant.now().isAfter(challenge.createdAt.plusSeconds(codeExpirationMinutes * 60L))) {
            challenges.remove(challengeToken);
            return new MfaVerifyResponse(false, null, "error.mfa.code_expired");
        }

        challenge.attempts++;

        if (!challenge.code.equals(code)) {
            return new MfaVerifyResponse(false, null, "error.mfa.invalid_code");
        }

        challenges.remove(challengeToken);
        log.info("MFA verified for user {}", challenge.userId);

        return new MfaVerifyResponse(true, challenge.userId.toString(), null);
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(codeLength);
        for (int i = 0; i < codeLength; i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }

    private String resolveEmail(String userEmail, String emailOverride) {
        return (emailOverride != null && !emailOverride.isBlank()) ? emailOverride : userEmail;
    }

    private static class PendingChallenge {
        final UUID userId;
        final String code;
        final Instant createdAt;
        int attempts = 0;

        PendingChallenge(UUID userId, String code, Instant createdAt) {
            this.userId = userId;
            this.code = code;
            this.createdAt = createdAt;
        }
    }
}
