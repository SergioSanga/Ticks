package com.ticks.auth.security;

import com.ticks.auth.config.JwtProperties;
import com.ticks.auth.config.EmailVerificationProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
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
        Map<String, Object> accessClaims = new HashMap<>(claims);
        accessClaims.put("type", "access");
        return buildToken(userId, accessClaims, jwtProperties.accessTokenExpiration());
    }

    public String generateAccessToken(UUID userId) {
        return generateAccessToken(userId, Map.of());
    }

    public String generateRefreshToken(UUID userId) {
        return buildToken(userId, Map.of("type", "refresh", "jti", UUID.randomUUID().toString()),
                jwtProperties.refreshTokenExpiration());
    }

    public String generateMfaLoginToken(UUID userId, String challengeToken) {
        return buildToken(userId, Map.of("type", "mfa_login", "challenge", challengeToken),
                jwtProperties.accessTokenExpiration());
    }

    public String extractMfaChallenge(String token) {
        if (!isTokenValid(token) || !"mfa_login".equals(extractClaim(token, claims -> claims.get("type")))) {
            throw new IllegalArgumentException("Invalid MFA login token");
        }
        return extractClaim(token, claims -> claims.get("challenge", String.class));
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
            Date expiration = extractExpiration(token);
            return expiration != null && expiration.after(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean isRefreshTokenValid(String token) {
        try {
            return isTokenValid(token) && "refresh".equals(extractClaim(token, claims -> claims.get("type")));
        } catch (JwtException | IllegalArgumentException e) {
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
