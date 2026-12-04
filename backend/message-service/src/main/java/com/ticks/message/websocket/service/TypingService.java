package com.ticks.message.websocket.service;

import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.service.ConversationAccessGuard;
import com.ticks.message.websocket.constants.WebSocketRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.exception.WebSocketForbiddenException;
import com.ticks.message.websocket.exception.WebSocketNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class TypingService {

    private final ConversationRepository conversationRepository;
    private final WorkspaceServiceClient workspaceServiceClient;
    private final RealtimeEventPublisher realtimeEventPublisher;
    private final ConversationAccessGuard conversationAccessGuard;

    public TypingService(
            ConversationRepository conversationRepository,
            WorkspaceServiceClient workspaceServiceClient,
            RealtimeEventPublisher realtimeEventPublisher,
            ConversationAccessGuard conversationAccessGuard) {
        this.conversationRepository = conversationRepository;
        this.workspaceServiceClient = workspaceServiceClient;
        this.realtimeEventPublisher = realtimeEventPublisher;
        this.conversationAccessGuard = conversationAccessGuard;
    }

    public void handleTyping(UUID channelId, UUID userId, boolean typing) {
        ConversationEntity channel = conversationRepository.findById(channelId)
                .orElseThrow(() -> new WebSocketNotFoundException("error.channel.notFound"));

        workspaceServiceClient.getWorkspaceMemberRole(channel.getWorkspaceId(), userId);
        try {
            conversationAccessGuard.ensureVisible(channel, userId);
        } catch (ForbiddenException ex) {
            throw new WebSocketForbiddenException(ex.getCode(), ex.getArgs());
        }

        RealtimeEventTypeEnum eventType = typing
                ? RealtimeEventTypeEnum.USER_TYPING
                : RealtimeEventTypeEnum.USER_STOPPED_TYPING;

        RealtimeEvent<Object> event = RealtimeEvent.now(
                eventType,
                channel.getWorkspaceId().toString(),
                channelId.toString(),
                Map.of("userId", userId.toString())
        );

        realtimeEventPublisher.publishToConversation(WebSocketRoutes.TOPIC_CONVERSATIONS + channelId, event);
    }
}
