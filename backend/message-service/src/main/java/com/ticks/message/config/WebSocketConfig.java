package com.ticks.message.config;

import com.ticks.message.config.properties.WebSocketProperties;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.exception.CustomStompErrorHandler;
import com.ticks.message.websocket.security.JwtHandshakeHandler;
import com.ticks.message.websocket.security.WebSocketAuthenticationInterceptor;
import lombok.RequiredArgsConstructor;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

@Configuration
@RequiredArgsConstructor
@EnableWebSocketMessageBroker
@EnableConfigurationProperties(WebSocketProperties.class)
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthenticationInterceptor authenticationInterceptor;
    private final CustomStompErrorHandler customStompErrorHandler;
    private final JwtHandshakeHandler jwtHandshakeHandler;
    private final WebSocketProperties properties;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(WebSocketRoutes.WS_MESSAGES)
                .setAllowedOriginPatterns("*")
                .setHandshakeHandler(jwtHandshakeHandler);
        registry.setErrorHandler(customStompErrorHandler);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        long heartbeat = properties.heartbeatIntervalMs();
        registry.setApplicationDestinationPrefixes(WebSocketRoutes.APP_PREFIX);
        registry.enableSimpleBroker(WebSocketRoutes.TOPIC_DEST, WebSocketRoutes.QUEUE_DEST)
            .setHeartbeatValue(new long[]{heartbeat, heartbeat})
            .setTaskScheduler(webSocketHeartbeatScheduler());
        registry.setUserDestinationPrefix(WebSocketRoutes.USER_PREFIX);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        WebSocketProperties.ChannelPool pool = properties.inbound();
        registration.interceptors(authenticationInterceptor);
        registration.taskExecutor()
            .corePoolSize(pool.corePoolSize())
            .maxPoolSize(pool.maxPoolSize())
            .queueCapacity(pool.queueCapacity());
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registration) {
        WebSocketProperties.ChannelPool pool = properties.outbound();
        registration.taskExecutor()
            .corePoolSize(pool.corePoolSize())
            .maxPoolSize(pool.maxPoolSize())
            .queueCapacity(pool.queueCapacity());
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registry) {
        WebSocketProperties.Transport transport = properties.transport();
        registry.setMessageSizeLimit(transport.maxMessageSize());
        registry.setSendBufferSizeLimit(transport.sendBufferSize());
        registry.setSendTimeLimit(transport.sendTimeLimitMs());
    }

    @Bean
    public ThreadPoolTaskScheduler webSocketHeartbeatScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("ws-heartbeat-");
        scheduler.initialize();
        return scheduler;
    }
}
