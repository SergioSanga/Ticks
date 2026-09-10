package com.ticks.gateway.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;

class GatewayConfigTest {

    private static final String FRONTEND_ORIGIN = "http://127.0.0.1:4200";

    private WebTestClient webClient;

    @BeforeEach
    void setUp() {
        var properties = new CorsProperties(List.of(FRONTEND_ORIGIN));
        var corsFilter = new GatewayConfig(properties).corsWebFilter();
        webClient = WebTestClient.bindToWebHandler(exchange -> {
                    exchange.getResponse().setStatusCode(HttpStatus.OK);
                    return exchange.getResponse().setComplete();
                })
                .webFilter(corsFilter)
                .configureClient()
                .baseUrl("http://localhost")
                .build();
    }

    @Test
    void allowsWorkspaceHeaderForAuthenticatedBrowserRequests() {
        webClient.options().uri("/api/v1/channels")
                .header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type,x-workspace-id")
                .exchange().expectStatus().isOk();
    }

    @Test
    void rejectsUnconfiguredOrigins() {
        webClient.options().uri("/api/v1/auth/register")
                .header(HttpHeaders.ORIGIN, "https://untrusted.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void rejectsBrowserSuppliedIdentityHeader() {
        webClient.options().uri("/api/v1/channels")
                .header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "x-user-id")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void allowsRegistrationPreflightFromConfiguredFrontend() {
        webClient.options()
                .uri("/api/v1/auth/register")
                .header(HttpHeaders.ORIGIN, FRONTEND_ORIGIN)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.POST.name())
                .header(
                        HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
                        "content-type,accept-language")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONTEND_ORIGIN)
                .expectHeader().valueEquals(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS,
                        "true");
    }
}
