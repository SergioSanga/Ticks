package com.ticks.auth.config;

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
                        .title("Auth Service API")
                        .version("v1.0")
                        .description("Authentication and Authorization service for Ticks application. Handles user registration, login, JWT tokens, and role management.")
                        .contact(new Contact()
                                .name("Ticks Team")
                                .email("team@ticks.com")));
    }
}
