package com.ticks.auth.security;

import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.databind.JsonNode;
import com.ticks.auth.config.OAuth2Properties;
import com.ticks.auth.exception.ApiExternalException;
import com.ticks.auth.exception.InvalidTokenException;

@Component
public class GoogleTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(GoogleTokenVerifier.class);

    private static final Set<String> GOOGLE_ISSUERS = Set.of(
            "https://accounts.google.com",
            "accounts.google.com"
    );

    private final OAuth2Properties properties;
    private final RestClient restClient;

    public GoogleTokenVerifier(OAuth2Properties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.restClient = restClientBuilder.build();
    }

    public GoogleUserInfo verify(String idToken) {
        JsonNode info = fetchTokenInfo(idToken);
        validateIssuer(info);
        validateEmailVerified(info);
        validateAudience(info);

        return new GoogleUserInfo(
                info.path("email").asText(),
                info.path("name").asText(null),
                info.path("picture").asText(null),
                info.path("sub").asText()
        );
    }

    private JsonNode fetchTokenInfo(String idToken) {
        JsonNode info;
        try {
            info = restClient.get()
                    .uri(properties.google().tokeninfoUrl(),
                            uriBuilder -> uriBuilder.queryParam("id_token", idToken).build())
                    .retrieve()
                    .onStatus(status -> status.is4xxClientError(),
                            (req, res) -> {
                                log.info("Google rejected the ID token");
                                throw new InvalidTokenException("error.oauth2.invalid_token");
                            })
                    .body(JsonNode.class);
        } catch (InvalidTokenException e) {
            throw e;
        } catch (RestClientException e) {
            log.warn("Google tokeninfo request failed: {}", e.getMessage());
            throw new ApiExternalException("error.oauth2.unavailable", e);
        }

        if (info == null || info.hasNonNull("error") || info.hasNonNull("error_description")) {
            throw new InvalidTokenException("error.oauth2.invalid_token");
        }
        return info;
    }

    private void validateIssuer(JsonNode info) {
        String issuer = info.path("iss").asText("");
        if (!GOOGLE_ISSUERS.contains(issuer)) {
            log.warn("Google token rejected: untrusted issuer [{}]", issuer);
            throw new InvalidTokenException("error.oauth2.invalid_token");
        }
    }

    private void validateEmailVerified(JsonNode info) {
        if (!info.path("email_verified").asBoolean(false)) {
            throw new InvalidTokenException("error.oauth2.email_not_verified");
        }
    }

    private void validateAudience(JsonNode info) {
        String clientId = properties.google().clientId();
        if (clientId == null || clientId.isBlank()) {
            return;
        }
        if (!clientId.equals(info.path("aud").asText())) {
            log.warn("Google token rejected: audience mismatch");
            throw new InvalidTokenException("error.oauth2.invalid_token");
        }
    }

    public record GoogleUserInfo(String email, String name, String picture, String subject) {}
}
