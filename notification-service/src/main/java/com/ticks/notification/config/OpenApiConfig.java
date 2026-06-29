package com.ticks.notification.config;

import com.ticks.notification.constants.SecurityConstants;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    public static final String USER_ID_SECURITY_SCHEME = "UserIdHeader";
    public static final String BEARER_SECURITY_SCHEME = "BearerJwt";

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .servers(List.of(
                        new Server().url("http://localhost:8084").description("Direct (notification-service)"),
                        new Server().url("http://localhost:8080").description("Via API Gateway (port 8080)")
                ))
                .info(new Info()
                        .title("Notification Service API")
                        .version("v1.0")
                        .description("""
                                Notification service for Ticks application. Handles user notifications, read/unread state.
                                
                                **Direct access** (port 8084): use `X-User-Id` header.
                                **Via Gateway** (port 8080): use `Bearer` token — gateway validates JWT and injects `X-User-Id`.
                                Use the `/api/notifications` paths when calling through the Gateway.
                                """)
                        .contact(new Contact()
                                .name("Ticks Team")
                                .email("team@ticks.com")))
                .components(new Components()
                        .addSecuritySchemes(USER_ID_SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name(SecurityConstants.USER_ID_HEADER))
                        .addSecuritySchemes(BEARER_SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT token (validated by API Gateway)")))
                .addSecurityItem(new SecurityRequirement().addList(USER_ID_SECURITY_SCHEME))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SECURITY_SCHEME));
    }
}
