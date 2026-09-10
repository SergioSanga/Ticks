package com.ticks.auth.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import com.ticks.auth.config.OAuth2Properties;
import com.ticks.auth.exception.ApiExternalException;
import com.ticks.auth.exception.InvalidTokenException;

@Component
public class GoogleTokenVerifier {

    private static final Set<String> GOOGLE_ISSUERS = Set.of(
            "https://accounts.google.com", "accounts.google.com");

    private final OAuth2Properties properties;
    private final NimbusJwtDecoder decoder;

    public GoogleTokenVerifier(OAuth2Properties properties, RestTemplateBuilder restTemplateBuilder) {
        this.properties = properties;
        this.decoder = NimbusJwtDecoder.withJwkSetUri(properties.google().jwkSetUri())
                .restOperations(restTemplateBuilder
                        .setConnectTimeout(Duration.ofSeconds(2))
                        .setReadTimeout(Duration.ofSeconds(3)).build())
                .build();
    }

    public GoogleUserInfo verify(String idToken) {
        String clientId = properties.google().clientId();
        if (clientId == null || clientId.isBlank()) {
            throw new ApiExternalException("error.oauth2.unavailable");
        }
        Jwt token = decode(idToken);
        validateIdentity(token, clientId);
        if (!Boolean.TRUE.equals(token.getClaim("email_verified"))) {
            throw new InvalidTokenException("error.oauth2.email_not_verified");
        }
        String email = token.getClaimAsString("email");
        String hostedDomain = token.getClaimAsString("hd");
        return new GoogleUserInfo(email, token.getClaimAsString("name"), token.getClaimAsString("picture"),
                token.getSubject(), email.endsWith("@gmail.com")
                        || (hostedDomain != null && !hostedDomain.isBlank()));
    }

    private Jwt decode(String idToken) {
        if (idToken == null || idToken.isBlank()) {
            throw new InvalidTokenException("error.oauth2.invalid_token");
        }
        try {
            return decoder.decode(idToken);
        } catch (BadJwtException | IllegalArgumentException e) {
            throw new InvalidTokenException("error.oauth2.invalid_token");
        } catch (JwtException e) {
            // Decoder errors can contain token data; do not log or propagate their details.
            throw new ApiExternalException("error.oauth2.unavailable");
        }
    }

    private void validateIdentity(Jwt token, String clientId) {
        String issuer = token.getClaimAsString("iss");
        String email = token.getClaimAsString("email");
        String authorizedParty = token.getClaimAsString("azp");
        if (issuer == null || !GOOGLE_ISSUERS.contains(issuer)
                || token.getAudience() == null || !token.getAudience().contains(clientId)
                || (token.getAudience().size() > 1 && !clientId.equals(authorizedParty))
                || (authorizedParty != null && !clientId.equals(authorizedParty))
                || token.getSubject() == null || token.getSubject().isBlank()
                || email == null || email.isBlank()
                || token.getExpiresAt() == null || !token.getExpiresAt().isAfter(Instant.now())) {
            throw new InvalidTokenException("error.oauth2.invalid_token");
        }
    }

    public record GoogleUserInfo(String email, String name, String picture, String subject,
                                 boolean authoritativeEmail) {}
}
