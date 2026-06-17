package com.ticks.message.websocket.service;

import com.ticks.message.websocket.dto.request.TestConnectionRequest;
import com.ticks.message.websocket.dto.response.TestConnectionResponse;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import org.springframework.stereotype.Service;

import java.security.Principal;

@Service
public class WebSocketTestService {

    public RealtimeEvent<TestConnectionResponse> buildTestConnectionEvent(
            TestConnectionRequest request,
            Principal principal
    ) {
        return buildTestConnectionEventForClient(request.clientId(), principal);
    }

    private RealtimeEvent<TestConnectionResponse> buildTestConnectionEventForClient(
            String clientId,
            Principal principal
    ) {
        String userId = principal.getName();

        TestConnectionResponse response = new TestConnectionResponse(
                "connected",
                userId,
                clientId
        );

        return RealtimeEvent.now(RealtimeEventTypeEnum.CONNECTION_TESTED, null, null, response);
    }
}
