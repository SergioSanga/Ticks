package com.ticks.auth.service;

import com.ticks.auth.dto.response.ResetChallengeResponse;

public interface PasswordResetService {

    ResetChallengeResponse createChallenge(String email);

    void verifyCode(String challengeToken, String code);

    void resetPassword(String challengeToken, String newPassword);
}
