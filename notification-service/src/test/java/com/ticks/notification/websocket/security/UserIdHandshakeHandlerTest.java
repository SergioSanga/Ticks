package com.ticks.notification.websocket.security;

import com.ticks.notification.constants.SecurityConstants;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServerHttpRequest;

import java.util.HashMap;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserIdHandshakeHandlerTest {

    private final UserIdHandshakeHandler handshakeHandler = new UserIdHandshakeHandler();

    @Test
    void determineUserCreatesUuidPrincipalFromGatewayHeader() {
        UUID userId = UUID.randomUUID();
        HttpHeaders headers = new HttpHeaders();
        headers.set(SecurityConstants.USER_ID_HEADER, userId.toString());
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getHeaders()).thenReturn(headers);

        var principal = handshakeHandler.determineUser(request, null, new HashMap<>());

        assertThat(principal).isNotNull();
        assertThat(principal.getName()).isEqualTo(userId.toString());
    }

    @Test
    void determineUserRejectsInvalidGatewayHeader() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(SecurityConstants.USER_ID_HEADER, "invalid");
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getHeaders()).thenReturn(headers);

        assertThat(handshakeHandler.determineUser(request, null, new HashMap<>())).isNull();
    }
}
