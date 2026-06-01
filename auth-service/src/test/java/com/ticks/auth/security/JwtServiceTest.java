package com.ticks.auth.security;

import com.ticks.auth.config.JwtProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties(
                "AE4MmrfIyD0+gEhZ0mYSfybvWE2zCh8cMe1/+T54eKQ=",
                900000L,
                604800000L
        );
        jwtService = new JwtService(props);
        jwtService.validateConfiguration();
    }

    @Test
    void generateAndExtractAccessToken() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId, "ADMIN");

        assertNotNull(token);
        assertEquals(3, token.split("\\.").length);
        assertEquals(userId, jwtService.extractUserId(token));
        assertEquals("ADMIN", jwtService.extractRole(token));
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
    void expiredTokenIsInvalid() throws InterruptedException {
        JwtProperties shortLived = new JwtProperties(
                "AE4MmrfIyD0+gEhZ0mYSfybvWE2zCh8cMe1/+T54eKQ=",
                1L,
                1L
        );
        JwtService shortService = new JwtService(shortLived);
        shortService.validateConfiguration();

        String token = shortService.generateAccessToken(UUID.randomUUID(), "MEMBER");
        Thread.sleep(10);
        assertFalse(shortService.isTokenValid(token));
    }

    @Test
    void invalidBase64KeyThrowsException() {
        JwtProperties badProps = new JwtProperties("too-short", 900000L, 604800000L);
        JwtService badService = new JwtService(badProps);
        assertThrows(Exception.class, badService::validateConfiguration);
    }

    @Test
    void tamperedTokenThrowsException() {
        UUID userId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId, "MEMBER");
        String tampered = token.substring(0, token.length() - 5) + "XXXXX";
        assertThrows(Exception.class, () -> jwtService.extractUserId(tampered));
    }
}
