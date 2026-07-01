package com.ticks.message.websocket.service;

import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.entity.ChannelEntity;
import com.ticks.message.entity.ChannelMemberEntity;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.repository.ChannelRepository;
import com.ticks.message.websocket.constants.ApiRoutes;
import com.ticks.message.websocket.constants.RealtimeEventTypeEnum;
import com.ticks.message.websocket.event.RealtimeEvent;
import com.ticks.message.websocket.exception.WebSocketForbiddenException;
import com.ticks.message.websocket.exception.WebSocketNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TypingServiceTest {

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private WorkspaceServiceClient workspaceServiceClient;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    private TypingService service;

    @BeforeEach
    void setUp() {
        service = new TypingService(channelRepository, workspaceServiceClient, realtimeEventPublisher);
    }

    @Test
    void handleTypingThrowsWhenChannelNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(channelRepository.findById(channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.handleTyping(channelId, userId, true))
            .isInstanceOf(WebSocketNotFoundException.class)
            .hasMessageContaining("error.channel.notFound");
        verify(realtimeEventPublisher, never()).publishToChannel(anyString(), any());
    }

    @Test
    void handleTypingThrowsWhenPrivateChannelAndUserIsNotMember() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ChannelEntity channel = privateChannelWithMember(workspaceId, channelId, UUID.randomUUID());

        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.handleTyping(channelId, userId, true))
            .isInstanceOf(WebSocketForbiddenException.class)
            .hasMessageContaining("error.channel.notMember");
    }

    @Test
    void handleTypingPublishesUserTypingForPublicChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ChannelEntity channel = publicChannel(workspaceId, channelId);

        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));

        service.handleTyping(channelId, userId, true);

        ArgumentCaptor<RealtimeEvent<Object>> eventCaptor = ArgumentCaptor.forClass(RealtimeEvent.class);
        verify(realtimeEventPublisher).publishToChannel(eq(ApiRoutes.TOPIC_CHANNELS + channelId), eventCaptor.capture());

        RealtimeEvent<Object> event = eventCaptor.getValue();
        assertThat(event.type()).isEqualTo(RealtimeEventTypeEnum.USER_TYPING);
        assertThat(event.payload()).isEqualTo(java.util.Map.of("userId", userId.toString()));
    }

    @Test
    void handleTypingPublishesUserStoppedTypingForPublicChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ChannelEntity channel = publicChannel(workspaceId, channelId);

        when(channelRepository.findById(channelId)).thenReturn(Optional.of(channel));

        service.handleTyping(channelId, userId, false);

        ArgumentCaptor<RealtimeEvent<Object>> eventCaptor = ArgumentCaptor.forClass(RealtimeEvent.class);
        verify(realtimeEventPublisher).publishToChannel(eq(ApiRoutes.TOPIC_CHANNELS + channelId), eventCaptor.capture());

        assertThat(eventCaptor.getValue().type()).isEqualTo(RealtimeEventTypeEnum.USER_STOPPED_TYPING);
    }

    private ChannelEntity publicChannel(UUID workspaceId, UUID channelId) {
        ChannelEntity channel = new ChannelEntity();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setType(ChannelTypeEnum.PUBLIC);
        return channel;
    }

    private ChannelEntity privateChannelWithMember(UUID workspaceId, UUID channelId, UUID memberId) {
        ChannelEntity channel = new ChannelEntity();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setType(ChannelTypeEnum.PRIVATE);
        ChannelMemberEntity member = new ChannelMemberEntity();
        member.setChannel(channel);
        member.setUserId(memberId);
        channel.getMembers().add(member);
        return channel;
    }
}
