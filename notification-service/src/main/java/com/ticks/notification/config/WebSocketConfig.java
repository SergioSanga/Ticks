package com.ticks.notification.config;

import com.ticks.notification.constants.SecurityConstants;
import com.ticks.notification.websocket.security.NotificationSubscriptionInterceptor;
import com.ticks.notification.websocket.security.UserIdHandshakeHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final UserIdHandshakeHandler handshakeHandler;
    private final NotificationSubscriptionInterceptor subscriptionInterceptor;

    public WebSocketConfig(
            UserIdHandshakeHandler handshakeHandler,
            NotificationSubscriptionInterceptor subscriptionInterceptor) {
        this.handshakeHandler = handshakeHandler;
        this.subscriptionInterceptor = subscriptionInterceptor;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(SecurityConstants.NOTIFICATIONS_WEBSOCKET_ENDPOINT)
                .setAllowedOriginPatterns("*")
                .setHandshakeHandler(handshakeHandler);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker(SecurityConstants.QUEUE_DESTINATION_PREFIX);
        registry.setUserDestinationPrefix(SecurityConstants.USER_DESTINATION_PREFIX);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(subscriptionInterceptor);
    }
}
