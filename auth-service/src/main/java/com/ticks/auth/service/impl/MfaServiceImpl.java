package com.ticks.auth.service.impl;

import com.ticks.auth.config.MfaProperties;
import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import com.ticks.auth.entity.MfaChallengeEntity;
import com.ticks.auth.entity.MfaSettingEntity;
import com.ticks.auth.entity.UserEntity;
import com.ticks.auth.exception.MfaException;
import com.ticks.auth.exception.NotFoundException;
import com.ticks.auth.mapper.MfaMapper;
import com.ticks.auth.repository.MfaChallengeRepository;
import com.ticks.auth.repository.MfaSettingRepository;
import com.ticks.auth.repository.UserRepository;
import com.ticks.auth.service.EmailService;
import com.ticks.auth.service.MfaService;
import com.ticks.auth.util.AfterCommit;

import org.springframework.transaction.PlatformTransactionManager;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class MfaServiceImpl implements MfaService {

    private static final Logger log = LoggerFactory.getLogger(MfaServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MfaSettingRepository mfaSettingRepository;
    private final MfaChallengeRepository mfaChallengeRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final MfaMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final MfaProperties properties;
    private final PlatformTransactionManager transactionManager;

    public MfaServiceImpl(
            MfaSettingRepository mfaSettingRepository,
            MfaChallengeRepository mfaChallengeRepository,
            UserRepository userRepository,
            EmailService emailService,
            MfaMapper mapper,
            PasswordEncoder passwordEncoder,
            MfaProperties properties,
            PlatformTransactionManager transactionManager
    ) {
        this.mfaSettingRepository = mfaSettingRepository;
        this.mfaChallengeRepository = mfaChallengeRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.transactionManager = transactionManager;
    }

    @Transactional(readOnly = true)
    @Override
    public boolean isMfaEnabled(UUID userId) {
        return mfaSettingRepository.existsByUserIdAndEnabledTrue(userId);
    }

    @Transactional
    @Override
    public MfaStatusResponse enableMfa(UUID userId, String userEmail) {
        MfaSettingEntity setting = mfaSettingRepository.findByUserId(userId)
                .orElseGet(() -> {
                    UserEntity user = userRepository.findById(userId)
                            .orElseThrow(() -> new NotFoundException("error.user.not_found"));
                    return new MfaSettingEntity(user);
                });

        setting.enable(MfaSettingEntity.MfaMethod.EMAIL, com.ticks.auth.util.Emails.normalize(userEmail));

        mfaSettingRepository.save(setting);
        log.info("MFA enabled for user {}", userId);

        return mapper.toStatusResponse(setting);
    }

    @Transactional
    @Override
    public void disableMfa(UUID userId) {
        invalidatePreviousChallenges(userId);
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

    @Transactional
    @Override
    public MfaSendCodeResponse sendCode(UUID userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("error.user.not_found"));

        MfaSettingEntity setting = mfaSettingRepository.findByUserId(userId)
                .filter(MfaSettingEntity::isEnabled)
                .orElseThrow(() -> new MfaException("error.mfa.not_enabled"));

        enforceResendCooldown(userId);

        invalidatePreviousChallenges(userId);

        String challengeToken = UUID.randomUUID().toString();
        String code = generateCode();

        MfaChallengeEntity entity = new MfaChallengeEntity(
                userId, challengeToken,
                LocalDateTime.now().plusMinutes(properties.codeExpirationMinutes())
        );
        entity.setCodeHash(passwordEncoder.encode(code));
        mfaChallengeRepository.save(entity);

        AfterCommit.run(() -> {
            try {
                emailService.sendMfaCode(user.getEmail(), code);
            } catch (RuntimeException ex) {
                AfterCommit.inNewTransaction(
                        transactionManager, () -> mfaChallengeRepository.delete(entity));
                throw ex;
            }
        });

        log.info("MFA code challenge created for user {}", userId);
        return new MfaSendCodeResponse(challengeToken);
    }

    @Transactional
    @Override
    public MfaVerifyResponse verifyCode(String challengeToken, String code) {
        MfaChallengeEntity entity = mfaChallengeRepository.findByChallengeToken(challengeToken)
                .orElse(null);

        if (entity == null || entity.isVerified()) {
            return new MfaVerifyResponse(false, null, "error.mfa.no_challenge");
        }

        if (entity.isExpired()) {
            entity.markVerified();
            mfaChallengeRepository.save(entity);
            return new MfaVerifyResponse(false, null, "error.mfa.code_expired");
        }

        if (entity.getAttempts() >= properties.maxAttemptsPerChallenge()) {
            entity.markVerified();
            mfaChallengeRepository.save(entity);
            return new MfaVerifyResponse(false, null, "error.mfa.max_attempts");
        }

        entity.incrementAttempts();

        if (!passwordEncoder.matches(code, entity.getCodeHash())) {
            mfaChallengeRepository.save(entity);
            return new MfaVerifyResponse(false, null, "error.mfa.invalid_code");
        }

        entity.markVerified();
        mfaChallengeRepository.save(entity);
        log.info("MFA verified for user {}", entity.getUserId());

        return new MfaVerifyResponse(true, entity.getUserId().toString(), null);
    }

    @Transactional
    @Override
    public void invalidateChallenges(UUID userId) {
        invalidatePreviousChallenges(userId);
    }

    @Transactional
    @Override
    public boolean canResendChallenge(UUID userId, String challengeToken) {
        return mfaChallengeRepository.findByChallengeToken(challengeToken)
                .filter(challenge -> challenge.getUserId().equals(userId) && !challenge.isVerified())
                .isPresent();
    }

    private void invalidatePreviousChallenges(UUID userId) {
        mfaChallengeRepository.findByUserIdAndVerifiedFalse(userId)
                .forEach(MfaChallengeEntity::markVerified);
    }

    private void enforceResendCooldown(UUID userId) {
        mfaChallengeRepository.findFirstByUserIdOrderByCreatedAtDesc(userId)
                .filter(challenge -> challenge.getCreatedAt()
                        .isAfter(LocalDateTime.now().minusSeconds(properties.resendCooldownSeconds())))
                .ifPresent(challenge -> { throw new MfaException("error.mfa.resend_cooldown"); });
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(properties.codeLength());
        for (int i = 0; i < properties.codeLength(); i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
    }
}
