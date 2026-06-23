package com.ticks.message.config;

import com.ticks.message.constants.SecurityConstants;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String USER_ID_SECURITY_SCHEME = "UserIdHeader";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Message Service API")
                        .version("v1.0")
                        .description("Messaging service for Ticks application. Handles channels, messages, direct messages, reactions, and file sharing.")
                        .contact(new Contact()
                                .name("Ticks Team")
                                .email("team@ticks.com")))
                .components(new Components()
                        .addSecuritySchemes(USER_ID_SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name(SecurityConstants.USER_ID_HEADER)))
                .addSecurityItem(new SecurityRequirement().addList(USER_ID_SECURITY_SCHEME));
    }
}
