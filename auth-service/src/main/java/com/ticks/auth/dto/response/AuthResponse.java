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
    String name
) {}
