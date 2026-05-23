package com.ticks.auth.service;

import com.ticks.auth.entity.MfaSetting;
import com.ticks.auth.entity.User;
import com.ticks.auth.repository.MfaSettingRepository;
import com.ticks.auth.repository.UserRepository;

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
public class MfaService {

    private static final Logger log = LoggerFactory.getLogger(MfaService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MfaSettingRepository mfaSettingRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    private final Map<String, PendingChallenge> challenges = new ConcurrentHashMap<>();

    private final int codeLength;
    private final int codeExpirationMinutes;
    private final int maxAttempts;

    public MfaService(
            MfaSettingRepository mfaSettingRepository,
            UserRepository userRepository,
            EmailService emailService,
            @Value("${application.mfa.code-length}") int codeLength,
            @Value("${application.mfa.code-expiration-minutes}") int codeExpirationMinutes,
            @Value("${application.mfa.max-attempts-per-challenge}") int maxAttempts,
            @Value("${application.mfa.resend-cooldown-seconds}") int resendCooldownSeconds
    ) {
        this.mfaSettingRepository = mfaSettingRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.codeLength = codeLength;
        this.codeExpirationMinutes = codeExpirationMinutes;
        this.maxAttempts = maxAttempts;
    }

    @Transactional(readOnly = true)
    public boolean isMfaEnabled(UUID userId) {
        return mfaSettingRepository.existsByUserIdAndEnabledTrue(userId);
    }

    @Transactional
    public MfaSetting enableMfa(User user, String emailOverride) {
        MfaSetting setting = mfaSettingRepository.findByUserId(user.getId())
                .orElseGet(() -> new MfaSetting(user));

        setting.setEnabled(true);
        setting.setMethod(MfaSetting.MfaMethod.EMAIL);
        if (emailOverride != null && !emailOverride.isBlank()) {
            setting.setEmail(emailOverride);
        } else {
            setting.setEmail(user.getEmail());
        }

        MfaSetting saved = mfaSettingRepository.save(setting);
        log.info("MFA enabled for user {}", user.getId());
        return saved;
    }

    @Transactional
    public void disableMfa(UUID userId) {
        mfaSettingRepository.findByUserId(userId).ifPresent(setting -> {
            setting.setEnabled(false);
            mfaSettingRepository.save(setting);
            log.info("MFA disabled for user {}", userId);
        });
    }

    @Transactional(readOnly = true)
    public MfaStatus getStatus(UUID userId) {
        return mfaSettingRepository.findByUserId(userId)
                .filter(MfaSetting::isEnabled)
                .map(setting -> new MfaStatus(true, setting.getMethod().name(), setting.getEmail()))
                .orElse(new MfaStatus(false, null, null));
    }

    @Transactional(readOnly = true)
    public String sendCode(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        MfaSetting setting = mfaSettingRepository.findByUserId(userId)
                .filter(MfaSetting::isEnabled)
                .orElseThrow(() -> new IllegalStateException("MFA is not enabled for this user"));

        String challengeToken = UUID.randomUUID().toString();
        String code = generateCode();

        String email = setting.getEmail() != null ? setting.getEmail() : user.getEmail();
        emailService.sendMfaCode(email, code);

        challenges.put(challengeToken, new PendingChallenge(userId, code, Instant.now()));
        log.info("MFA code sent for user {}", userId);

        return challengeToken;
    }

    public VerificationResult verifyCode(String challengeToken, String code) {
        PendingChallenge challenge = challenges.get(challengeToken);

        if (challenge == null) {
            return VerificationResult.invalid("No challenge found or already used");
        }

        if (challenge.attempts >= maxAttempts) {
            challenges.remove(challengeToken);
            return VerificationResult.invalid("Maximum attempts exceeded");
        }

        if (Instant.now().isAfter(challenge.createdAt.plusSeconds(codeExpirationMinutes * 60L))) {
            challenges.remove(challengeToken);
            return VerificationResult.invalid("Code has expired");
        }

        challenge.attempts++;

        if (!challenge.code.equals(code)) {
            return VerificationResult.invalid("Invalid code");
        }

        challenges.remove(challengeToken);
        log.info("MFA verified for user {}", challenge.userId);
        return VerificationResult.valid(challenge.userId);
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(codeLength);
        for (int i = 0; i < codeLength; i++) {
            code.append(RANDOM.nextInt(10));
        }
        return code.toString();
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

    public static class MfaStatus {
        private final boolean enabled;
        private final String method;
        private final String email;

        public MfaStatus(boolean enabled, String method, String email) {
            this.enabled = enabled;
            this.method = method;
            this.email = email;
        }

        public boolean isEnabled() { return enabled; }
        public String getMethod() { return method; }
        public String getEmail() { return email; }
    }

    public static class VerificationResult {
        private final boolean valid;
        private final UUID userId;
        private final String error;

        private VerificationResult(boolean valid, UUID userId, String error) {
            this.valid = valid;
            this.userId = userId;
            this.error = error;
        }

        static VerificationResult valid(UUID userId) {
            return new VerificationResult(true, userId, null);
        }

        static VerificationResult invalid(String error) {
            return new VerificationResult(false, null, error);
        }

        public boolean isValid() { return valid; }
        public UUID getUserId() { return userId; }
        public String getError() { return error; }
    }
}
