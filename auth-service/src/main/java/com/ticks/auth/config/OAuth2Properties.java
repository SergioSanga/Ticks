package com.ticks.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.oauth2")
public record OAuth2Properties(Google google) {

    public record Google(
            String tokeninfoUrl,
            String clientId
    ) {
        public Google {
            if (tokeninfoUrl == null || tokeninfoUrl.isBlank()) {
                tokeninfoUrl = "https://oauth2.googleapis.com/tokeninfo";
            }
        }
    }
}
