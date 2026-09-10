package com.ticks.auth.security;

import com.ticks.auth.config.JwtProperties;
import com.ticks.auth.config.EmailVerificationProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final EmailVerificationProperties EMAIL_VERIFICATION_PROPERTIES =
            new EmailVerificationProperties("http://localhost:4200", 10, 60);

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties(
                "AE4MmrfIyD0+gEhZ0mYSfybvWE2zCh8cMe1/+T54eKQ=",
                900000L,
                604800000L
        );
        jwtService = new JwtService(props, EMAIL_VERIFICATION_PROPERTIES);
        jwtService.validateConfiguration();
    }

    @Test
    void generateAndExtractAccessToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId);

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
        assertEquals(userId, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void generateAndExtractRefreshToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateRefreshToken(userId);

        assertNotNull(token);
        assertEquals(userId, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void tokenPurposesCannotBeInterchanged() {
        UUID userId = UUID.randomUUID();
        String access = jwtService.generateAccessToken(userId, java.util.Map.of("type", "refresh"));
        assertEquals("access", jwtService.extractClaim(access, claims -> claims.get("type")));
        assertFalse(jwtService.isRefreshTokenValid(access));
        assertFalse(jwtService.isRefreshTokenValid(jwtService.generateVerificationToken(userId)));
        assertTrue(jwtService.isRefreshTokenValid(jwtService.generateRefreshToken(userId)));
    }

    @Test
    void malformedTokensReturnFalse() {
        assertFalse(jwtService.isTokenValid("invalid.token"));
        assertFalse(jwtService.isTokenValid(null));
        assertFalse(jwtService.isRefreshTokenValid("invalid.token"));
    }

    @Test
    void expiredTokenIsInvalid() throws InterruptedException {
        JwtProperties shortLived = new JwtProperties(
                "AE4MmrfIyD0+gEhZ0mYSfybvWE2zCh8cMe1/+T54eKQ=",
                1L,
                1L
        );
        JwtService shortService = new JwtService(shortLived, EMAIL_VERIFICATION_PROPERTIES);
        shortService.validateConfiguration();

        String token = shortService.generateAccessToken(UUID.randomUUID());
        Thread.sleep(10);
        assertFalse(shortService.isTokenValid(token));
    }

    @Test
    void invalidBase64KeyThrowsException() {
        JwtProperties badProps = new JwtProperties("too-short", 900000L, 604800000L);
        JwtService badService = new JwtService(badProps, EMAIL_VERIFICATION_PROPERTIES);
        assertThrows(Exception.class, badService::validateConfiguration);
    }

    @Test
    void tamperedTokenThrowsException() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId);
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";
        assertThrows(Exception.class, () -> jwtService.extractUserId(tampered));
    }
}
