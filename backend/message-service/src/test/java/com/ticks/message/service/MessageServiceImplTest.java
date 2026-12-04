package com.ticks.message.service;

import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.aiservice.client.AiServiceFeignClient;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.mapper.MessageMapper;
import com.ticks.message.repository.ConversationMemberRepository;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.repository.MessageReactionRepository;
import com.ticks.message.repository.MessageRepository;
import com.ticks.message.service.impl.MessageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

import java.time.LocalDateTime;
import java.util.ArrayList;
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
class MessageServiceImplTest {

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
        service = new MessageServiceImpl(conversationRepository, messageRepository, messageMapper, workspaceServiceClient, messageAttachmentResolver, conversationAccessGuard, userBlockService, messageReactionRepository, aiServiceFeignClient, conversationMemberRepository);
    }

    @Test
    void workspaceSearchUsesExclusiveNextDayWithCombinedFilters() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDate day = LocalDate.of(2026, 9, 10);
        Pageable pageable = PageRequest.of(0, 20);
        when(messageRepository.searchByContentInWorkspace(workspaceId, userId, channelId,
            "hello", day.atStartOfDay(), day.plusDays(1).atStartOfDay(), pageable))
            .thenReturn(Page.empty());

        assertThat(service.searchMessagesInWorkspace(workspaceId, userId, "hello", channelId,
            day, day, null, pageable)).isEmpty();
        verify(messageRepository).searchByContentInWorkspace(workspaceId, userId, channelId,
            "hello", day.atStartOfDay(), day.plusDays(1).atStartOfDay(), pageable);
    }

    @Test
    void workspaceSearchCombinesAuthorAndDates() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDate day = LocalDate.of(2026, 9, 10);
        Pageable pageable = PageRequest.of(0, 20);
        when(messageRepository.searchByContentAndAuthorInWorkspace(workspaceId, userId, null,
            "hello", day.atStartOfDay(), day.plusDays(1).atStartOfDay(), userId, pageable))
            .thenReturn(Page.empty());
        assertThat(service.searchMessagesInWorkspace(workspaceId, userId, "hello", null,
            day, day, userId, pageable)).isEmpty();
    }

    @Test
    void createChannelMessageThrowsWhenChannelNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null, null);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendMessage(channelId, userId, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.conversation.notFound");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void createChannelMessageThrowsWhenPrivateChannelAndUserIsNotMember() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null, null);
        ConversationEntity channel = channel(workspaceId, channelId);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        doThrow(new ForbiddenException("error.channel.notMember"))
            .when(conversationAccessGuard).ensureVisible(channel, userId);

        assertThatThrownBy(() -> service.sendMessage(channelId, userId, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.notMember");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void createChannelMessageSavesMessageInPublicChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null, null);
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity messageEntity = new MessageEntity();
        MessageResponseDto expected = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageMapper.toEntity(request)).thenReturn(messageEntity);
        when(messageRepository.save(messageEntity)).thenReturn(messageEntity);
        when(messageMapper.toResponse(messageEntity)).thenReturn(expected);

        MessageResponseDto result = service.sendMessage(channelId, userId, request);

        assertThat(result).isEqualTo(expected);
        assertThat(messageEntity.getConversation()).isSameAs(channel);
        assertThat(messageEntity.getUserId()).isEqualTo(userId);
        verify(messageRepository).save(messageEntity);
    }

    @Test
    void createChannelMessageSetsParentWhenParentIdProvided() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, parentId, null);
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity messageEntity = new MessageEntity();
        MessageEntity parentEntity = new MessageEntity();
        MessageResponseDto expected = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            parentId, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageMapper.toEntity(request)).thenReturn(messageEntity);
        when(messageRepository.findByIdAndConversation_Id(parentId, channelId)).thenReturn(Optional.of(parentEntity));
        when(messageRepository.save(messageEntity)).thenReturn(messageEntity);
        when(messageMapper.toResponse(messageEntity)).thenReturn(expected);

        MessageResponseDto result = service.sendMessage(channelId, userId, request);

        assertThat(result).isEqualTo(expected);
        assertThat(messageEntity.getParent()).isSameAs(parentEntity);
    }

    @Test
    void createChannelMessageThrowsWhenParentNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, parentId, null);
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity messageEntity = new MessageEntity();

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageMapper.toEntity(request)).thenReturn(messageEntity);
        when(messageRepository.findByIdAndConversation_Id(parentId, channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendMessage(channelId, userId, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.message.parentNotFound");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void editChannelMessageThrowsWhenChannelNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");

        when(conversationRepository.findById(channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.editMessage(channelId, messageId, userId, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.conversation.notFound");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void editChannelMessageThrowsWhenPrivateChannelAndUserIsNotMember() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");
        ConversationEntity channel = channel(workspaceId, channelId);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        doThrow(new ForbiddenException("error.channel.notMember"))
            .when(conversationAccessGuard).ensureVisible(channel, userId);

        assertThatThrownBy(() -> service.editMessage(channelId, messageId, userId, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.notMember");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void editChannelMessageThrowsWhenMessageNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");
        ConversationEntity channel = channel(workspaceId, channelId);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.findByIdAndConversation_Id(messageId, channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.editMessage(channelId, messageId, userId, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.message.notFound");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void editChannelMessageThrowsWhenUserIsNotAuthor() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity existing = new MessageEntity();
        existing.setUserId(UUID.randomUUID());

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.findByIdAndConversation_Id(messageId, channelId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.editMessage(channelId, messageId, userId, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.message.edit.forbidden");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void editChannelMessageUpdatesContentAndMarksEdited() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited content");
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity existing = new MessageEntity();
        existing.setId(messageId);
        existing.setUserId(userId);
        MessageResponseDto expected = new MessageResponseDto(
            messageId, channelId, workspaceId, userId,
            null, "Edited content", MessageTypeEnum.TEXT, true, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.findByIdAndConversation_Id(messageId, channelId)).thenReturn(Optional.of(existing));
        when(messageRepository.findByParent_IdIn(any())).thenReturn(List.of());
        when(messageRepository.save(existing)).thenReturn(existing);
        when(messageMapper.toResponse(existing)).thenReturn(expected);

        MessageResponseDto result = service.editMessage(channelId, messageId, userId, request);

        assertThat(result).isEqualTo(expected);
        assertThat(existing.getEdited()).isTrue();
        verify(messageMapper).updateEntityFromRequest(request, existing);
        verify(messageRepository).save(existing);
    }

    @Test
    void deleteChannelMessageThrowsWhenChannelNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(conversationRepository.findById(channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteMessage(channelId, messageId, userId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.conversation.notFound");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void deleteChannelMessageThrowsWhenMessageNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, channelId);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.findByIdAndConversation_Id(messageId, channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteMessage(channelId, messageId, userId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.message.notFound");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void deleteChannelMessageThrowsWhenUserIsNotAuthor() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity existing = new MessageEntity();
        existing.setUserId(UUID.randomUUID());

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.findByIdAndConversation_Id(messageId, channelId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.deleteMessage(channelId, messageId, userId))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.message.delete.forbidden");

        verify(messageRepository, never()).save(any());
    }

    @Test
    void deleteChannelMessageAppliesTombstone() {
        UUID channelId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity existing = new MessageEntity();
        existing.setId(messageId);
        existing.setUserId(userId);
        MessageResponseDto expected = new MessageResponseDto(
            messageId, channelId, workspaceId, userId,
            null, "", MessageTypeEnum.TEXT, false, false, true, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.findByIdAndConversation_Id(messageId, channelId)).thenReturn(Optional.of(existing));
        when(messageRepository.findByParent_IdIn(any())).thenReturn(List.of());
        when(messageRepository.save(existing)).thenReturn(existing);
        when(messageMapper.toResponse(existing)).thenReturn(expected);

        MessageResponseDto result = service.deleteMessage(channelId, messageId, userId);

        assertThat(result).isEqualTo(expected);
        verify(messageMapper).applyTombstone(existing);
        verify(messageRepository).save(existing);
    }

    @Test
    void getChannelMessagesThrowsWhenChannelNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(conversationRepository.findById(channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMessages(channelId, userId, null, 50))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.conversation.notFound");
    }

    @Test
    void getChannelMessagesThrowsWhenPrivateChannelAndUserIsNotMember() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        ConversationEntity channel = channel(workspaceId, channelId);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        doThrow(new ForbiddenException("error.channel.notMember"))
            .when(conversationAccessGuard).ensureVisible(channel, userId);

        assertThatThrownBy(() -> service.getMessages(channelId, userId, null, 50))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.notMember");
    }

    @Test
    void getChannelMessagesReturnsMappedMessagesForPublicChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity messageEntity = new MessageEntity();
        MessageResponseDto dto = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            null, "Hello", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.findByConversation_IdOrderByCreatedAtDesc(eq(channelId), any(Pageable.class)))
            .thenReturn(new ArrayList<>(List.of(messageEntity)));
        when(messageMapper.toResponse(messageEntity)).thenReturn(dto);

        List<MessageResponseDto> result = service.getMessages(channelId, userId, null, 50);

        assertThat(result).containsExactly(dto);
    }

    @Test
    void searchMessagesThrowsWhenChannelNotFound() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.searchMessages(channelId, userId, "hello", null, null, null, pageable))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.conversation.notFound");
    }

    @Test
    void searchMessagesThrowsWhenPrivateChannelAndUserIsNotMember() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20);
        ConversationEntity channel = channel(workspaceId, channelId);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        doThrow(new ForbiddenException("error.channel.notMember"))
            .when(conversationAccessGuard).ensureVisible(channel, userId);

        assertThatThrownBy(() -> service.searchMessages(channelId, userId, "hello", null, null, null, pageable))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.channel.notMember");
    }

    @Test
    void searchMessagesReturnsPagedResultsForPublicChannel() {
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        LocalDate from = LocalDate.of(2026, 1, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        Pageable pageable = PageRequest.of(0, 20);
        ConversationEntity channel = channel(workspaceId, channelId);
        MessageEntity messageEntity = new MessageEntity();
        MessageResponseDto dto = new MessageResponseDto(
            UUID.randomUUID(), channelId, workspaceId, userId,
            null, "hello world", MessageTypeEnum.TEXT, false, false, false, now, now, 0L, List.of(), ConversationTypeEnum.CHANNEL);

        when(conversationRepository.findById(channelId)).thenReturn(Optional.of(channel));
        when(messageRepository.searchByContent(
            channelId, "hello", from.atStartOfDay(), to.atTime(23, 59, 59), pageable))
            .thenReturn(new PageImpl<>(List.of(messageEntity)));
        when(messageMapper.toResponse(messageEntity)).thenReturn(dto);

        Page<MessageResponseDto> result = service.searchMessages(channelId, userId, "hello", from, to, null, pageable);

        assertThat(result.getContent()).containsExactly(dto);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void createDirectMessageThrowsWhenUsersAreBlocked() {
        UUID conversationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID otherUserId = UUID.randomUUID();
        CreateMessageRequestDto request = new CreateMessageRequestDto("Hello", MessageTypeEnum.TEXT, null, null);
        ConversationEntity dm = direct(conversationId, userId, otherUserId);

        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(dm));
        when(userBlockService.isBlockedBetween(userId, otherUserId)).thenReturn(true);

        assertThatThrownBy(() -> service.sendMessage(conversationId, userId, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.block.blocked");

        verify(messageRepository, never()).save(any());
    }

    private ConversationEntity direct(UUID workspaceId, UUID user1Id, UUID user2Id) {
        ConversationEntity dm = new ConversationEntity();
        dm.setId(workspaceId);
        dm.setWorkspaceId(workspaceId);
        dm.setType(ConversationTypeEnum.DIRECT);

        ConversationMemberEntity member1 = new ConversationMemberEntity();
        member1.setConversation(dm);
        member1.setUserId(user1Id);
        dm.getMembers().add(member1);

        ConversationMemberEntity member2 = new ConversationMemberEntity();
        member2.setConversation(dm);
        member2.setUserId(user2Id);
        dm.getMembers().add(member2);

        return dm;
    }

    private ConversationEntity channel(UUID workspaceId, UUID channelId) {
        ConversationEntity channel = new ConversationEntity();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setType(ConversationTypeEnum.CHANNEL);
        return channel;
    }
}
