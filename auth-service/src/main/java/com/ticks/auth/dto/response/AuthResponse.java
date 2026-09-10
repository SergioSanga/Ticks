package com.ticks.auth.dto.response;

import lombok.ToString;

import java.util.UUID;

public record AuthResponse(
    @ToString.Exclude String accessToken,
    @ToString.Exclude String refreshToken,
    long expiresIn,
    UUID userId,
    String email,
    String username,
    String name,
    @ToString.Exclude String mfaChallengeToken
) {
    public AuthResponse(String accessToken, String refreshToken, long expiresIn, UUID userId,
                        String email, String username, String name) {
        this(accessToken, refreshToken, expiresIn, userId, email, username, name, null);
    }

    public static AuthResponse mfaRequired(String challengeToken) {
        return new AuthResponse(null, null, 0, null, null, null, null, challengeToken);
    }
}
