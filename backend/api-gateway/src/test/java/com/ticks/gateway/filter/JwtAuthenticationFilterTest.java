package com.ticks.gateway.filter;

import com.ticks.gateway.config.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    private final JwtTokenProvider provider = mock(JwtTokenProvider.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(provider);

    @Test
    void stripsSpoofedIdentityOnPublicEndpoints() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/auth/login")
                .header("X-User-Id", "spoofed"));
        filter.filter(exchange, forwarded -> {
            assertNull(forwarded.getRequest().getHeaders().getFirst("X-User-Id"));
            return Mono.empty();
        }).block();
    }

    @Test
    void mfaSettingsRequireAuthentication() {
        for (String action : new String[]{"status", "enable", "disable", "send-code"}) {
            var exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/api/v1/auth/mfa/" + action)
                    .header("X-User-Id", "spoofed"));
            filter.filter(exchange, ignored -> {
                fail("Unauthenticated request reached the service");
                return Mono.empty();
            }).block();
            assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        }
    }

    @Test
    void replacesClientIdentityWithVerifiedSubject() {
        when(provider.validateToken("access")).thenReturn(true);
        when(provider.getUserIdFromToken("access")).thenReturn("verified-user");
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/v1/users/me")
                .header("Authorization", "Bearer access").header("X-User-Id", "spoofed"));
        filter.filter(exchange, forwarded -> {
            assertEquals(java.util.List.of("verified-user"), forwarded.getRequest().getHeaders().get("X-User-Id"));
            return Mono.empty();
        }).block();
    }

    @Test
    void validatesNotificationWebSocketQueryTokenAndInjectsIdentity() {
        when(provider.validateToken("access")).thenReturn(true);
        when(provider.getUserIdFromToken("access")).thenReturn("verified-user");
        var exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/ws/notifications?token=access")
                        .header("Authorization", "Bearer ignored")
                        .header("X-User-Id", "spoofed"));

        filter.filter(exchange, forwarded -> {
            assertEquals(
                    java.util.List.of("verified-user"),
                    forwarded.getRequest().getHeaders().get("X-User-Id"));
            return Mono.empty();
        }).block();
    }
}
