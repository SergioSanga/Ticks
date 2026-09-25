package com.ticks.message.service;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.UnreadStateResponseDto;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.exception.AiServiceException;
import com.ticks.message.exception.BadRequestException;
import com.ticks.message.exception.DownstreamServiceException;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.aiservice.client.AiServiceFeignClient;
import com.ticks.message.gateway.aiservice.dto.request.AiSummarizeRequest;
import com.ticks.message.gateway.aiservice.dto.response.AiSummarizeResponse;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.mapper.MessageMapper;
import com.ticks.message.repository.ConversationMemberRepository;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageReactionRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.impl.MessageServiceImpl;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessageUnreadSummaryTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private MessageMapper messageMapper;

    @Mock
    private WorkspaceServiceClient workspaceServiceClient;

    @Mock
    private MessageAttachmentResolver messageAttachmentResolver;

    @Mock
    private ConversationAccessGuard conversationAccessGuard;

    @Mock
    private UserBlockService userBlockService;

    @Mock
    private MessageReactionRepository messageReactionRepository;

    @Mock
    private AiServiceFeignClient aiServiceFeignClient;

    @Mock
    private ConversationMemberRepository conversationMemberRepository;

    private MessageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new MessageServiceImpl(conversationRepository, messageRepository, messageMapper,
            workspaceServiceClient, messageAttachmentResolver, conversationAccessGuard, userBlockService,
            messageReactionRepository, aiServiceFeignClient, conversationMemberRepository);
    }

    @Test
    void unreadStateZeroReturnsNullFirstIdAndNeverQueriesFirstUnread() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, LocalDateTime.now().minusDays(1));
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(eq(conversationId), eq(userId), any(LocalDateTime.class)))
            .thenReturn(0L);

        UnreadStateResponseDto dto = service.getUnreadState(workspaceId, userId, conversationId);

        assertThat(dto.conversationId()).isEqualTo(conversationId);
        assertThat(dto.unreadCount()).isZero();
        assertThat(dto.firstUnreadMessageId()).isNull();
        verify(messageRepository, never()).findUnread(any(), any(), any(), any(PageRequest.class));
    }

    @Test
    void unreadStateReturnsFirstUnreadMessageId() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID firstId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, LocalDateTime.now().minusDays(1));
        MessageEntity firstUnread = new MessageEntity();
        firstUnread.setId(firstId);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(eq(conversationId), eq(userId), any(LocalDateTime.class)))
            .thenReturn(2L);
        when(messageRepository.findUnread(eq(conversationId), eq(userId), any(LocalDateTime.class),
            any(PageRequest.class))).thenReturn(List.of(firstUnread));

        UnreadStateResponseDto dto = service.getUnreadState(workspaceId, userId, conversationId);

        assertThat(dto.unreadCount()).isEqualTo(2);
        assertThat(dto.firstUnreadMessageId()).isEqualTo(firstId);
    }

    @Test
    void unreadStateWithoutMembershipRowIsForbidden() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUnreadState(workspaceId, userId, conversationId))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.conversation.notMember");

        verify(messageRepository, never()).countUnread(any(), any(), any());
    }

    @Test
    void unreadStateOtherWorkspaceIsNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID otherWorkspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(otherWorkspaceId, conversationId);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.getUnreadState(workspaceId, userId, conversationId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.conversation.notFound");

        verify(conversationMemberRepository, never()).findByConversation_IdAndUserId(any(), any());
        verify(messageRepository, never()).countUnread(any(), any(), any());
    }

    @Test
    void unreadStatePropagatesAccessDeniedFromGuard() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        doThrow(new ForbiddenException("error.conversation.notMember"))
            .when(conversationAccessGuard).ensureVisible(channel, userId);

        assertThatThrownBy(() -> service.getUnreadState(workspaceId, userId, conversationId))
            .isInstanceOf(ForbiddenException.class);

        verify(messageRepository, never()).countUnread(any(), any(), any());
    }

    @Test
    void unreadBaselineUsesLastReadAtWhenPresent() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime lastReadAt = LocalDateTime.now().minusHours(2);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, lastReadAt);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, lastReadAt)).thenReturn(1L);
        when(messageRepository.findUnread(eq(conversationId), eq(userId), eq(lastReadAt), any(PageRequest.class)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno")));

        service.getUnreadState(workspaceId, userId, conversationId);

        verify(messageRepository).countUnread(conversationId, userId, lastReadAt);
    }

    @Test
    void unreadBaselineFallsBackToJoinedAtWhenLastReadNull() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime joinedAt = LocalDateTime.now().minusDays(3);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, null);
        member.setJoinedAt(joinedAt);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, joinedAt)).thenReturn(0L);

        service.getUnreadState(workspaceId, userId, conversationId);

        verify(messageRepository).countUnread(conversationId, userId, joinedAt);
    }

    @Test
    void markReadUpdatesLastReadAtOnExistingRow() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, null);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));

        service.markConversationRead(workspaceId, userId, conversationId);

        ArgumentCaptor<ConversationMemberEntity> captor =
            ArgumentCaptor.forClass(ConversationMemberEntity.class);
        verify(conversationMemberRepository).save(captor.capture());
        assertThat(captor.getValue().getLastReadAt()).isNotNull();
        assertThat(captor.getValue()).isSameAs(member);
    }

    @Test
    void markReadWithoutMembershipRowIsSilentAndNeverInserts() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.empty());

        service.markConversationRead(workspaceId, userId, conversationId);

        verify(conversationMemberRepository, never()).save(any());
        verify(conversationMemberRepository, never()).saveAndFlush(any());
    }

    @Test
    void markReadOtherWorkspaceIsNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID otherWorkspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(otherWorkspaceId, conversationId);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.markConversationRead(workspaceId, userId, conversationId))
            .isInstanceOf(NotFoundException.class);

        verify(conversationMemberRepository, never()).save(any());
    }

    @Test
    void summarizeBelowThresholdThrowsBadRequestAndNeverCallsAi() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, LocalDateTime.now().minusDays(1));
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(eq(conversationId), eq(userId), any(LocalDateTime.class)))
            .thenReturn(1L);

        assertThatThrownBy(() -> service.summarizeUnread(workspaceId, userId, conversationId))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("error.unread.notEnoughUnread");

        verify(aiServiceFeignClient, never()).summarize(any());
        verify(conversationMemberRepository, never()).save(any());
    }

    @Test
    void summarizeZeroUnreadThrowsBadRequestAndNeverCallsAi() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, LocalDateTime.now().minusDays(1));
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(eq(conversationId), eq(userId), any(LocalDateTime.class)))
            .thenReturn(0L);

        assertThatThrownBy(() -> service.summarizeUnread(workspaceId, userId, conversationId))
            .isInstanceOf(BadRequestException.class);

        verify(aiServiceFeignClient, never()).summarize(any());
    }

    @Test
    void summarizeOkMapsResponseAndSendsChronologicalAsc() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime baseline = LocalDateTime.now().minusDays(1);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, baseline);
        MessageEntity first = message(UUID.randomUUID(), "primer mensaje");
        MessageEntity second = message(UUID.randomUUID(), "segundo mensaje");
        MessageEntity third = message(UUID.randomUUID(), "tercer mensaje");
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, baseline)).thenReturn(3L);
        when(messageRepository.findUnread(conversationId, userId, baseline, PageRequest.of(0, 1)))
            .thenReturn(List.of(first));
        when(messageRepository.findUnreadLatest(conversationId, userId, baseline, PageRequest.of(0, 100)))
            .thenReturn(List.of(third, second, first)); // DESC (newest first)
        when(aiServiceFeignClient.summarize(any(AiSummarizeRequest.class)))
            .thenReturn(new AiSummarizeResponse("resumen x"));

        UnreadSummaryResponseDto dto = service.summarizeUnread(workspaceId, userId, conversationId);

        assertThat(dto.conversationId()).isEqualTo(conversationId);
        assertThat(dto.unreadCount()).isEqualTo(3);
        assertThat(dto.summarizedCount()).isEqualTo(3);
        assertThat(dto.firstUnreadMessageId()).isEqualTo(first.getId());
        assertThat(dto.summary()).isEqualTo("resumen x");

        ArgumentCaptor<AiSummarizeRequest> captor = ArgumentCaptor.forClass(AiSummarizeRequest.class);
        verify(aiServiceFeignClient).summarize(captor.capture());
        AiSummarizeRequest sent = captor.getValue();
        assertThat(sent.messages()).containsExactly("primer mensaje", "segundo mensaje", "tercer mensaje");
        assertThat(sent.userId()).isEqualTo(userId.toString());
        assertThat(sent.workspaceId()).isEqualTo(workspaceId.toString());
        assertThat(sent.conversationId()).isEqualTo(conversationId.toString());
    }

    @Test
    void summarizeNeverTouchesReadState() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime baseline = LocalDateTime.now().minusDays(1);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, baseline);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, baseline)).thenReturn(2L);
        when(messageRepository.findUnread(conversationId, userId, baseline, PageRequest.of(0, 1)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno")));
        when(messageRepository.findUnreadLatest(conversationId, userId, baseline, PageRequest.of(0, 100)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno"), message(UUID.randomUUID(), "dos")));
        when(aiServiceFeignClient.summarize(any(AiSummarizeRequest.class)))
            .thenReturn(new AiSummarizeResponse("ok"));

        service.summarizeUnread(workspaceId, userId, conversationId);

        verify(conversationMemberRepository, never()).save(any());
        verify(conversationMemberRepository, never()).saveAndFlush(any());
        verify(conversationMemberRepository, never()).saveAll(any(Iterable.class));
    }

    @Test
    void summarizeAiDownMapsToUnavailable() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime baseline = LocalDateTime.now().minusDays(1);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, baseline);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, baseline)).thenReturn(2L);
        when(messageRepository.findUnread(conversationId, userId, baseline, PageRequest.of(0, 1)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno")));
        when(messageRepository.findUnreadLatest(conversationId, userId, baseline, PageRequest.of(0, 100)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno"), message(UUID.randomUUID(), "dos")));
        when(aiServiceFeignClient.summarize(any(AiSummarizeRequest.class)))
            .thenThrow(new DownstreamServiceException("ai-service", 503, "service unavailable", "/v1/ai/summarize"));

        assertThatThrownBy(() -> service.summarizeUnread(workspaceId, userId, conversationId))
            .isInstanceOf(AiServiceException.class)
            .hasMessageContaining("error.unread.aiUnavailable");
    }

    @Test
    void summarizeInvalidResponseMapsToInvalidResponseError() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime baseline = LocalDateTime.now().minusDays(1);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, baseline);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, baseline)).thenReturn(2L);
        when(messageRepository.findUnread(conversationId, userId, baseline, PageRequest.of(0, 1)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno")));
        when(messageRepository.findUnreadLatest(conversationId, userId, baseline, PageRequest.of(0, 100)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno"), message(UUID.randomUUID(), "dos")));
        when(aiServiceFeignClient.summarize(any(AiSummarizeRequest.class)))
            .thenReturn(new AiSummarizeResponse("   "));

        assertThatThrownBy(() -> service.summarizeUnread(workspaceId, userId, conversationId))
            .isInstanceOf(AiServiceException.class)
            .hasMessageContaining("error.unread.aiInvalidResponse");
    }

    @Test
    void summarizeFeignTimeoutMapsToTimeoutError() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime baseline = LocalDateTime.now().minusDays(1);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, baseline);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, baseline)).thenReturn(2L);
        when(messageRepository.findUnread(conversationId, userId, baseline, PageRequest.of(0, 1)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno")));
        when(messageRepository.findUnreadLatest(conversationId, userId, baseline, PageRequest.of(0, 100)))
            .thenReturn(List.of(message(UUID.randomUUID(), "uno"), message(UUID.randomUUID(), "dos")));
        when(aiServiceFeignClient.summarize(any(AiSummarizeRequest.class)))
            // isTimeout() walks the message for "timed out" → maps to error.unread.aiTimeout
            .thenThrow(new FeignException(504, "Request timed out") { });

        assertThatThrownBy(() -> service.summarizeUnread(workspaceId, userId, conversationId))
            .isInstanceOf(AiServiceException.class)
            .hasMessageContaining("error.unread.aiTimeout");
    }

    @Test
    void summarizeCapsToNewestMessagesDroppingOldest() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        LocalDateTime baseline = LocalDateTime.now().minusDays(1);
        ConversationEntity channel = channel(workspaceId, conversationId);
        ConversationMemberEntity member = member(channel, userId, baseline);
        // 105 unread: newest 100 fetched (DESC), reversed to ASC, then char-cap applied.
        // Each message is 40 chars → 100 * 41 = 4040 chars > 3000 → oldest dropped.
        List<MessageEntity> newestHundred = new java.util.ArrayList<>();
        for (int index = 0; index < 100; index++) {
            newestHundred.add(message(UUID.randomUUID(), String.format("m%03d %s", index, "x".repeat(34))));
        }
        newestHundred.sort((left, right) -> right.getContent().compareTo(left.getContent())); // DESC by name
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(channel));
        when(conversationMemberRepository.findByConversation_IdAndUserId(conversationId, userId))
            .thenReturn(Optional.of(member));
        when(messageRepository.countUnread(conversationId, userId, baseline)).thenReturn(105L);
        when(messageRepository.findUnread(conversationId, userId, baseline, PageRequest.of(0, 1)))
            .thenReturn(List.of(newestHundred.get(99)));
        when(messageRepository.findUnreadLatest(conversationId, userId, baseline, PageRequest.of(0, 100)))
            .thenReturn(newestHundred); // DESC (index 0 = newest)
        when(aiServiceFeignClient.summarize(any(AiSummarizeRequest.class)))
            .thenReturn(new AiSummarizeResponse("resumen"));

        UnreadSummaryResponseDto dto = service.summarizeUnread(workspaceId, userId, conversationId);

        assertThat(dto.unreadCount()).isEqualTo(105);
        ArgumentCaptor<AiSummarizeRequest> captor = ArgumentCaptor.forClass(AiSummarizeRequest.class);
        verify(aiServiceFeignClient).summarize(captor.capture());
        List<String> sent = captor.getValue().messages();
        int joinedLength = sent.stream().mapToInt(text -> text.length() + 1).sum();
        assertThat(joinedLength).isLessThanOrEqualTo(3000);
        // Newest message survives
        assertThat(sent.getLast()).startsWith("m099");
        // Oldest ones were dropped by the char cap (4000 chars > 3000)
        assertThat(sent.size()).isLessThan(100);
        assertThat(sent.getFirst()).doesNotStartWith("m000"); // oldest dropped
        // Remaining window keeps chronological ASC order
        for (int index = 1; index < sent.size(); index++) {
            assertThat(sent.get(index)).isGreaterThan(sent.get(index - 1));
        }
    }

    private MessageEntity message(UUID id, String content) {
        MessageEntity message = new MessageEntity();
        message.setId(id);
        message.setContent(content);
        return message;
    }

    private ConversationMemberEntity member(ConversationEntity conversation, UUID userId, LocalDateTime lastReadAt) {
        ConversationMemberEntity member = new ConversationMemberEntity();
        member.setConversation(conversation);
        member.setUserId(userId);
        member.setLastReadAt(lastReadAt);
        if (member.getJoinedAt() == null) {
            member.setJoinedAt(LocalDateTime.now().minusMonths(1));
        }
        conversation.getMembers().add(member);
        return member;
    }

    private ConversationEntity channel(UUID workspaceId, UUID conversationId) {
        ConversationEntity channel = new ConversationEntity();
        channel.setId(conversationId);
        channel.setWorkspaceId(workspaceId);
        channel.setType(ConversationTypeEnum.CHANNEL);
        channel.setVisibility(ChannelVisibilityEnum.PUBLIC);
        return channel;
    }
}

