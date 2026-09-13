package com.ticks.notification.websocket.security;

import com.ticks.notification.constants.SecurityConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.UUID;

@Slf4j
@Component
public class NotificationSubscriptionInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command) || StompCommand.SUBSCRIBE.equals(command)) {
            requireValidPrincipal(accessor.getUser(), message);
        }
        if (StompCommand.SUBSCRIBE.equals(command)) {
            requireNotificationsDestination(accessor.getDestination(), message);
        }
        return message;
    }

    private void requireValidPrincipal(Principal principal, Message<?> message) {
        try {
            UUID.fromString(principal.getName());
        } catch (IllegalArgumentException | NullPointerException exception) {
            log.warn("Rejected STOMP frame with missing or invalid user principal");
            throw new MessageDeliveryException(message, "Authenticated user principal is required");
        }
    }

    private void requireNotificationsDestination(String destination, Message<?> message) {
        if (!SecurityConstants.USER_NOTIFICATIONS_DESTINATION.equals(destination)) {
            log.warn("Rejected notification SUBSCRIBE to destination {}", destination);
            throw new MessageDeliveryException(message, "Subscription destination is not permitted");
        }
    }
}
