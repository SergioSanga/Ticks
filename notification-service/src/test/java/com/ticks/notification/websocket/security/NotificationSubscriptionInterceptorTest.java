package com.ticks.notification.websocket.security;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import java.security.Principal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationSubscriptionInterceptorTest {

    private final NotificationSubscriptionInterceptor interceptor =
            new NotificationSubscriptionInterceptor();

    @Test
    void connectRequiresUuidPrincipal() {
        assertThatThrownBy(() -> interceptor.preSend(message(StompCommand.CONNECT, null, null), null))
                .isInstanceOf(MessageDeliveryException.class);
    }

    @Test
    void subscribeAllowsAuthenticatedUserNotificationDestination() {
        Message<byte[]> message = message(
                StompCommand.SUBSCRIBE,
                "/user/queue/notifications",
                () -> UUID.randomUUID().toString());

        assertThat(interceptor.preSend(message, null)).isSameAs(message);
    }

    @Test
    void subscribeRejectsOtherDestinations() {
        Message<byte[]> message = message(
                StompCommand.SUBSCRIBE,
                "/queue/notifications",
                () -> UUID.randomUUID().toString());

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOf(MessageDeliveryException.class);
    }

    private Message<byte[]> message(StompCommand command, String destination, Principal principal) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setLeaveMutable(true);
        accessor.setDestination(destination);
        accessor.setUser(principal);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
