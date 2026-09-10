package com.ticks.auth.service;

import com.ticks.auth.dto.response.MfaSendCodeResponse;
import com.ticks.auth.dto.response.MfaStatusResponse;
import com.ticks.auth.dto.response.MfaVerifyResponse;
import java.util.UUID;

public interface MfaService {

    boolean isMfaEnabled(UUID userId);

    MfaStatusResponse enableMfa(UUID userId, String userEmail, String emailOverride);

    void disableMfa(UUID userId);

    MfaStatusResponse getStatus(UUID userId);

    MfaSendCodeResponse sendCode(UUID userId);

    MfaVerifyResponse verifyCode(String challengeToken, String code);

    void invalidateChallenges(UUID userId);

    boolean canResendChallenge(UUID userId, String challengeToken);
}
