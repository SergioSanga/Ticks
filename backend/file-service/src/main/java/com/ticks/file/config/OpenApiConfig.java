package com.ticks.file.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String USER_ID_SECURITY_SCHEME = "UserIdHeader";
    public static final String BEARER_JWT_SCHEME = "BearerJwt";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("File Service API")
                        .description("File and folder management service for Ticks application.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Ticks Team")
                                .email("team@ticks.com")))
                .servers(List.of(
                        new Server().url("http://localhost:8085").description("Local development"),
                        new Server().url("https://api.ticks.com").description("Production")
                ))
                .components(new Components()
                        .addSecuritySchemes(USER_ID_SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-User-Id"))
                        .addSecuritySchemes(BEARER_JWT_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement()
                        .addList(BEARER_JWT_SCHEME)
                        .addList(USER_ID_SECURITY_SCHEME));
    }
}
