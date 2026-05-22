package com.ticks.message.config;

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
                        .title("Message Service API")
                        .version("v1.0")
                        .description("Messaging service for Ticks application. Handles channels, messages, direct messages, reactions, and file sharing.")
                        .contact(new Contact()
                                .name("Ticks Team")
                                .email("team@ticks.com")));
    }
}
