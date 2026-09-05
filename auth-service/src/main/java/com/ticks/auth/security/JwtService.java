package com.ticks.auth.security;

import com.ticks.auth.config.JwtProperties;
import com.ticks.auth.config.EmailVerificationProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Service
public class JwtService {

    private final JwtProperties jwtProperties;
    private final EmailVerificationProperties emailVerificationProperties;

    public JwtService(JwtProperties jwtProperties,
                      EmailVerificationProperties emailVerificationProperties) {
        this.jwtProperties = jwtProperties;
        this.emailVerificationProperties = emailVerificationProperties;
    }

    @PostConstruct
    void validateConfiguration() {
        getSigningKey();
    }

    public String generateAccessToken(UUID userId, Map<String, Object> claims) {
        return buildToken(userId, claims, jwtProperties.accessTokenExpiration());
    }

    public String generateAccessToken(UUID userId) {
        return generateAccessToken(userId, Map.of());
    }

    public String generateRefreshToken(UUID userId) {
        return buildToken(userId, Map.of("jti", UUID.randomUUID().toString()), jwtProperties.refreshTokenExpiration());
    }

    public String generateVerificationToken(UUID userId) {
        long expirationMillis = Duration.ofMinutes(
                emailVerificationProperties.tokenExpirationMinutes()
        ).toMillis();
        return buildToken(userId, Map.of("type", "email_verification"), expirationMillis);
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(extractClaim(token, Claims::getSubject));
    }

    public <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }

    public boolean isTokenValid(String token) {
        try {
            return !extractExpiration(token).before(new Date());
        } catch (ExpiredJwtException e) {
            return false;
        }
    }

    private String buildToken(UUID userId, Map<String, Object> claims, long expirationMillis) {
        Instant now = Instant.now();

        return Jwts.builder()
                .claims(claims)
                .subject(userId.toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMillis)))
                .signWith(getSigningKey())
                .compact();
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey getSigningKey() {
        byte[] keyBytes = Decoders.BASE64.decode(jwtProperties.secretKey());
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
