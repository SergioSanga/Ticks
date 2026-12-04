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
    private static final String TOKEN_QUERY_PARAM = "token";

    private final JwtTokenProvider tokenProvider;

    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider) {
        this.tokenProvider = tokenProvider;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();

        if (SecurityRoutes.isPublic(request)) {
            ServerHttpRequest publicRequest = request.mutate()
                    .headers(headers -> headers.remove(USER_ID_HEADER))
                    .build();
            return chain.filter(exchange.mutate().request(publicRequest).build());
        }

        String token = extractToken(request);

        if (token == null || !tokenProvider.validateToken(token)) {
            return unauthorizedResponse(exchange);
        }

        String userId = tokenProvider.getUserIdFromToken(token);
        ServerHttpRequest modifiedRequest = request.mutate()
                .header(USER_ID_HEADER, userId)
                .build();

        return chain.filter(exchange.mutate().request(modifiedRequest).build());
    }

    private String extractToken(ServerHttpRequest request) {
        if (SecurityRoutes.isNotificationWebSocketHandshake(request)) {
            return request.getQueryParams().getFirst(TOKEN_QUERY_PARAM);
        }
        String bearerToken = request.getHeaders().getFirst(AUTHORIZATION_HEADER);
        if (bearerToken != null && bearerToken.startsWith(BEARER_PREFIX)) {
            return bearerToken.substring(BEARER_PREFIX.length());
        }
        if (SecurityRoutes.isWebSocketHandshake(request)) {
            return request.getQueryParams().getFirst(TOKEN_QUERY_PARAM);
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
