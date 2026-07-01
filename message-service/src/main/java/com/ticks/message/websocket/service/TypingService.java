package com.ticks.message.websocket.service;

import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.entity.ChannelEntity;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ChannelRepository;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.exception.WebSocketForbiddenException;
import com.ticks.message.websocket.exception.WebSocketNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;

@Service
public class TypingService {

    private final ChannelRepository channelRepository;
    private final WorkspaceServiceClient workspaceServiceClient;
    private final RealtimeEventPublisher realtimeEventPublisher;

    public TypingService(
            ChannelRepository channelRepository,
            WorkspaceServiceClient workspaceServiceClient,
            RealtimeEventPublisher realtimeEventPublisher) {
        this.channelRepository = channelRepository;
        this.workspaceServiceClient = workspaceServiceClient;
        this.realtimeEventPublisher = realtimeEventPublisher;
    }

    public void handleTyping(UUID channelId, UUID userId, boolean typing) {
        ChannelEntity channel = channelRepository.findById(channelId)
                .orElseThrow(() -> new WebSocketNotFoundException("error.channel.notFound"));

        workspaceServiceClient.getWorkspaceMemberRole(channel.getWorkspaceId(), userId);
        ensureVisibleFor(channel, userId);

        RealtimeEventTypeEnum eventType = typing
                ? RealtimeEventTypeEnum.USER_TYPING
                : RealtimeEventTypeEnum.USER_STOPPED_TYPING;

        RealtimeEvent<Object> event = RealtimeEvent.now(
                eventType,
                channel.getWorkspaceId().toString(),
                channelId.toString(),
                Map.of("userId", userId.toString())
        );

        realtimeEventPublisher.publishToChannel(ApiRoutes.TOPIC_CHANNELS + channelId, event);
    }

    private boolean isMember(ChannelEntity channel, UUID userId) {
        return channel.getMembers().stream()
                .anyMatch(member -> userId.equals(member.getUserId()));
    }

    private void ensureVisibleFor(ChannelEntity channel, UUID userId) {
        if (channel.getType() == ChannelTypeEnum.PUBLIC) {
            return;
        }
        if (!isMember(channel, userId)) {
            throw new WebSocketForbiddenException("error.channel.notMember");
        }
    }
}
