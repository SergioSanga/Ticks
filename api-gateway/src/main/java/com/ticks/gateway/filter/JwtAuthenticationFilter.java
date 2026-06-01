package com.ticks.gateway.filter;

import com.ticks.gateway.config.JwtTokenProvider;
import com.ticks.gateway.config.SecurityRoutes;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_ROLE_HEADER = "X-User-Role";

    private final JwtTokenProvider tokenProvider;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        if (SecurityRoutes.isPublic(request)) {
            return chain.filter(exchange);
        }

        if (!hasAuthorizationHeader(request)) {
            return unauthorizedResponse(exchange);
        }

        String token = extractToken(request);

        if (!tokenProvider.validateToken(token)) {
            return unauthorizedResponse(exchange);
        }

        String userId = tokenProvider.getUserIdFromToken(token);
        String role = tokenProvider.getRoleFromToken(token);
        ServerHttpRequest.Builder requestBuilder = request.mutate()
                .header(USER_ID_HEADER, userId);

        if (role != null && !role.isBlank()) {
            requestBuilder.header(USER_ROLE_HEADER, role);
        }

        ServerHttpRequest modifiedRequest = requestBuilder.build();

        return chain.filter(exchange.mutate().request(modifiedRequest).build());
    }

    private boolean hasAuthorizationHeader(ServerHttpRequest request) {
        return request.getHeaders().containsKey(AUTHORIZATION_HEADER);
    }

    private String extractToken(ServerHttpRequest request) {
        String bearerToken = request.getHeaders().getFirst(AUTHORIZATION_HEADER);
        if (bearerToken != null && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        return null;
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatusCode.valueOf(HttpStatus.UNAUTHORIZED.value()));
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
