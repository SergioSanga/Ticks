package com.ticks.message.websocket.service;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationTypeEnum;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TypingServiceTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private WorkspaceServiceClient workspaceServiceClient;

    @Mock
    private RealtimeEventPublisher realtimeEventPublisher;

    @Mock
    private ConversationAccessGuard conversationAccessGuard;

    private TypingService service;

    @BeforeEach
    void setUp() {
        service = new TypingService(conversationRepository, workspaceServiceClient, realtimeEventPublisher, conversationAccessGuard);
    }

    @Test
    void handleTypingThrowsWhenChannelNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(conversationRepository.findById(channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.handleTyping(channelId, userId, true))
            .isInstanceOf(WebSocketNotFoundException.class)
            .hasMessageContaining("error.channel.notFound");
        verify(realtimeEventPublisher, never()).publishToConversation(anyString(), any());
    }

    @Test
    void handleTypingThrowsWhenPrivateChannelAndUserIsNotMember() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, channelId, ChannelVisibilityEnum.PRIVATE);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        doThrow(new ForbiddenException("error.channel.notMember"))
            .when(conversationAccessGuard).ensureVisible(channel, userId);

        assertThatThrownBy(() -> service.handleTyping(channelId, userId, true))
            .isInstanceOf(WebSocketForbiddenException.class)
            .hasMessageContaining("error.channel.notMember");
    }

    @Test
    void handleTypingPublishesUserTypingForPublicChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, channelId, ChannelVisibilityEnum.PUBLIC);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));

        service.handleTyping(channelId, userId, true);

        ArgumentCaptor<RealtimeEvent<Object>> eventCaptor = ArgumentCaptor.forClass(RealtimeEvent.class);
        verify(realtimeEventPublisher).publishToConversation(eq(WebSocketRoutes.TOPIC_CONVERSATIONS + channelId), eventCaptor.capture());

        RealtimeEvent<Object> event = eventCaptor.getValue();
        assertThat(event.type()).isEqualTo(RealtimeEventTypeEnum.USER_TYPING);
        assertThat(event.payload()).isEqualTo(java.util.Map.of("userId", userId.toString()));
    }

    @Test
    void handleTypingPublishesUserStoppedTypingForPublicChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, channelId, ChannelVisibilityEnum.PUBLIC);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));

        service.handleTyping(channelId, userId, false);

        ArgumentCaptor<RealtimeEvent<Object>> eventCaptor = ArgumentCaptor.forClass(RealtimeEvent.class);
        verify(realtimeEventPublisher).publishToConversation(eq(WebSocketRoutes.TOPIC_CONVERSATIONS + channelId), eventCaptor.capture());

        assertThat(eventCaptor.getValue().type()).isEqualTo(RealtimeEventTypeEnum.USER_STOPPED_TYPING);
    }

    private ConversationEntity channel(UUID workspaceId, UUID channelId, ChannelVisibilityEnum visibility) {
        ConversationEntity channel = new ConversationEntity();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setType(ConversationTypeEnum.CHANNEL);
        channel.setVisibility(visibility);
        return channel;
    }
}
