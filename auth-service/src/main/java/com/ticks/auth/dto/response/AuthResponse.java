package com.ticks.auth.dto.response;

import java.util.UUID;

public record AuthResponse(
    String accessToken,
    String refreshToken,
    long expiresIn,
    UUID userId,
    String email,
    String username,
    String name
) {}
