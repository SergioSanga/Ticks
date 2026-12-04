package com.ticks.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.oauth2")
public record OAuth2Properties(Google google) {

    public record Google(
            String jwkSetUri,
            String clientId
    ) {
        public Google {
            if (jwkSetUri == null || jwkSetUri.isBlank()) {
                jwkSetUri = "https://www.googleapis.com/oauth2/v3/certs";
            }
        }
    }
}
