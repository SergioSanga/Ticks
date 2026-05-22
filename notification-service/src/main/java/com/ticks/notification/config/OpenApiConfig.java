package com.ticks.notification.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Notification Service API")
                        .version("v1.0")
                        .description("Notification service for Ticks application. Handles real-time notifications, preferences, muting, and do-not-disturb settings.")
                        .contact(new Contact()
                                .name("Ticks Team")
                                .email("team@ticks.com")));
    }
}
