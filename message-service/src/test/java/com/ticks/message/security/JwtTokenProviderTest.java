package com.ticks.message.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {
    private static final String SECRET = "AE4MmrfIyD0+gEhZ0mYSfybvWE2zCh8cMe1/+T54eKQ=";
    private final JwtTokenProvider provider = new JwtTokenProvider(SECRET);

    @Test
    void acceptsOnlyValidAccessTokens() {
        assertTrue(provider.validateToken(token("access", UUID.randomUUID().toString(), Instant.now().plusSeconds(60))));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"refresh", "email_verification", "reset", ""})
    void rejectsOtherTokenPurposes(String type) {
        assertFalse(provider.validateToken(token(type, UUID.randomUUID().toString(), Instant.now().plusSeconds(60))));
    }

    @Test
    void rejectsMissingOrInvalidIdentityAndExpiration() {
        assertFalse(provider.validateToken(token("access", null, Instant.now().plusSeconds(60))));
        assertFalse(provider.validateToken(token("access", "not-a-uuid", Instant.now().plusSeconds(60))));
        assertFalse(provider.validateToken(token("access", UUID.randomUUID().toString(), null)));
        assertFalse(provider.validateToken(token("access", UUID.randomUUID().toString(), Instant.now().minusSeconds(60))));
        assertFalse(provider.validateToken("malformed"));
        assertFalse(provider.validateToken(null));
    }

    private String token(String type, String subject, Instant expiration) {
        return Jwts.builder().claim("type", type).subject(subject)
                .expiration(expiration == null ? null : Date.from(expiration))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET))).compact();
    }
}
