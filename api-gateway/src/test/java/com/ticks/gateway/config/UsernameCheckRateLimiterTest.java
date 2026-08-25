package com.ticks.gateway.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter.Response;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UsernameCheckRateLimiterTest {

    private static final int MAX_PER_MINUTE = 5;

    private ReactiveStringRedisTemplate redisTemplate;
    private UsernameCheckRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        redisTemplate = mock(ReactiveStringRedisTemplate.class);
        var properties = new UsernameCheckRateLimitProperties(MAX_PER_MINUTE, 60);
        rateLimiter = new UsernameCheckRateLimiter(redisTemplate, properties);
    }

    @Test
    void allowsRequestWhenCountIsWithinLimit() {
        stubIncrement(3L);

        StepVerifier.create(rateLimiter.isAllowed("auth-user-check", "192.168.0.1"))
                .expectNextMatches(Response::isAllowed)
                .verifyComplete();
    }

    @Test
    void allowsRequestWhenCountEqualsLimit() {
        stubIncrement((long) MAX_PER_MINUTE);

        StepVerifier.create(rateLimiter.isAllowed("auth-user-check", "192.168.0.1"))
                .expectNextMatches(Response::isAllowed)
                .verifyComplete();
    }

    @Test
    void rejectsRequestWhenCountExceedsLimit() {
        stubIncrement((long) MAX_PER_MINUTE + 1);

        StepVerifier.create(rateLimiter.isAllowed("auth-user-check", "192.168.0.1"))
                .expectNextMatches(response -> !response.isAllowed())
                .verifyComplete();
    }

    @Test
    void allowsRequestWhenRedisReturnsEmptyResult() {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), anyList()))
                .thenReturn(Flux.empty());

        StepVerifier.create(rateLimiter.isAllowed("auth-user-check", "192.168.0.1"))
                .expectNextMatches(Response::isAllowed)
                .verifyComplete();
    }

    private void stubIncrement(long count) {
        when(redisTemplate.execute(any(RedisScript.class), anyList(), anyList()))
                .thenReturn(Flux.just(count));
    }
}
