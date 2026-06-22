package com.ticks.message.config;

import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.exception.CustomStompErrorHandler;
import com.ticks.message.websocket.security.WebSocketAuthenticationInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@RequiredArgsConstructor
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthenticationInterceptor authenticationInterceptor;
    private final CustomStompErrorHandler customStompErrorHandler;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(ApiRoutes.WS_MESSAGES)
                .setAllowedOriginPatterns("*");
        registry.setErrorHandler(customStompErrorHandler);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes(ApiRoutes.APP_PREFIX);
        registry.enableSimpleBroker(ApiRoutes.TOPIC_DEST, ApiRoutes.QUEUE_DEST);
        registry.setUserDestinationPrefix(ApiRoutes.USER_PREFIX);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authenticationInterceptor);
    }
}
