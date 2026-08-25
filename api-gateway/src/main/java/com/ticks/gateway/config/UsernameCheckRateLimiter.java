package com.ticks.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.RateLimiter;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component("usernameCheckRateLimiter")
public class UsernameCheckRateLimiter implements RateLimiter<UsernameCheckRateLimiter.Config> {

    private static final String KEY_PREFIX = "rl:username-check:";
    private static final RedisScript<Long> INCREMENT_AND_EXPIRE = new DefaultRedisScript<>(
            "local count = redis.call('incr', KEYS[1])\n" +
            "if count == 1 then\n" +
            "  redis.call('expire', KEYS[1], ARGV[1])\n" +
            "end\n" +
            "return count",
            Long.class
    );

    private final ReactiveStringRedisTemplate redisTemplate;
    private final UsernameCheckRateLimitProperties properties;

    public UsernameCheckRateLimiter(ReactiveStringRedisTemplate redisTemplate,
                                    UsernameCheckRateLimitProperties properties) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
    }

    @Override
    public Mono<Response> isAllowed(String routeId, String key) {
        return redisTemplate.execute(INCREMENT_AND_EXPIRE, List.of(KEY_PREFIX + key),
                        List.of(String.valueOf(properties.windowSeconds())))
                .next()
                .defaultIfEmpty(0L)
                .map(count -> new Response(count <= properties.maxRequestsPerMinute(), Map.of()));
    }

    @Override
    public Class<Config> getConfigClass() {
        return Config.class;
    }

    @Override
    public Config newConfig() {
        return new Config();
    }

    @Override
    public Map<String, Config> getConfig() {
        return Map.of();
    }

    public static class Config {
    }
}
