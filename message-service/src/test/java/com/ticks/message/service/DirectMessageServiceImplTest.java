package com.ticks.message.service;

import com.ticks.message.constants.MessageTypeEnum;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.dto.response.DmMessageResponseDto;
import com.ticks.message.entity.DirectMessageEntity;
import com.ticks.message.entity.DmMessageEntity;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.mapper.DirectMessageMapper;
import com.ticks.message.mapper.DmMessageMapper;
import com.ticks.message.repository.DirectMessageRepository;
import com.ticks.message.repository.DmMessageRepository;
import com.ticks.message.service.impl.DirectMessageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DirectMessageServiceImplTest {

    @Mock
    private DirectMessageRepository directMessageRepository;

    @Mock
    private DmMessageRepository dmMessageRepository;

    @Mock
    private DirectMessageMapper directMessageMapper;

    @Mock
    private DmMessageMapper dmMessageMapper;

    private DirectMessageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DirectMessageServiceImpl(
            directMessageRepository, dmMessageRepository, directMessageMapper, dmMessageMapper
        );
    }

    @Test
    void openConversationReturnsExistingDm() {
        UUID workspaceId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DirectMessageEntity existing = dmEntity(workspaceId, requesterId, targetUserId);
        DirectMessageResponseDto expected = new DirectMessageResponseDto(
                UUID.randomUUID(), workspaceId, requesterId, targetUserId, now, now
        );

        when(directMessageRepository.findConversation(workspaceId, requesterId, targetUserId))
            .thenReturn(Optional.of(existing));
        when(directMessageMapper.toResponse(existing)).thenReturn(expected);

        DirectMessageResponseDto result = service.openConversation(workspaceId, requesterId, targetUserId);

        assertThat(result).isSameAs(expected);
        verify(directMessageRepository, never()).save(any());
    }

    @Test
    void openConversationCreatesNewDmWhenNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DirectMessageResponseDto expected = new DirectMessageResponseDto(
            UUID.randomUUID(), workspaceId, requesterId, targetUserId, now, now
        );

        when(directMessageRepository.findConversation(workspaceId, requesterId, targetUserId))
            .thenReturn(Optional.empty());
        when(directMessageRepository.save(any(DirectMessageEntity.class)))
            .thenAnswer(inv -> inv.getArgument(0));
        when(directMessageMapper.toResponse(any(DirectMessageEntity.class))).thenReturn(expected);

        DirectMessageResponseDto result = service.openConversation(workspaceId, requesterId, targetUserId);

        assertThat(result).isSameAs(expected);
        verify(directMessageRepository).save(any(DirectMessageEntity.class));
    }

    @Test
    void openConversationOrdersUserIdsDeterministically() {
        UUID workspaceId = UUID.randomUUID();
        UUID userA = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID userB = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");
        LocalDateTime now = LocalDateTime.now();

        when(directMessageRepository.findConversation(workspaceId, userA, userB))
                .thenReturn(Optional.empty());
        when(directMessageRepository.save(any(DirectMessageEntity.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(directMessageMapper.toResponse(any())).thenReturn(
                new DirectMessageResponseDto(UUID.randomUUID(), workspaceId, userA, userB, now, now)
        );

        service.openConversation(workspaceId, userA, userB);

        ArgumentCaptor<DirectMessageEntity> captor = ArgumentCaptor.forClass(DirectMessageEntity.class);
        verify(directMessageRepository).save(captor.capture());
        DirectMessageEntity saved = captor.getValue();

        assertThat(saved.getUser1Id()).isEqualTo(userA);
        assertThat(saved.getUser2Id()).isEqualTo(userB);
    }

    @Test
    void getConversationsReturnsMappedList() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DirectMessageEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        DirectMessageResponseDto dto = new DirectMessageResponseDto(
                UUID.randomUUID(), workspaceId, userId, UUID.randomUUID(), now, now
        );

        when(directMessageRepository.findAllByWorkspaceAndUser(workspaceId, userId)).thenReturn(List.of(dm));
        when(directMessageMapper.toResponse(dm)).thenReturn(dto);

        List<DirectMessageResponseDto> result = service.getConversations(workspaceId, userId);

        assertThat(result).containsExactly(dto);
    }

    @Test
    void sendMessageThrowsWhenDmNotFound() {
        UUID dmId = UUID.randomUUID();
        UUID senderId = UUID.randomUUID();
        CreateDmMessageRequestDto request = new CreateDmMessageRequestDto("Hello", MessageTypeEnum.TEXT);

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendMessage(dmId, senderId, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.dm.notFound");

        verify(dmMessageRepository, never()).save(any());
    }

    @Test
    void sendMessageThrowsWhenUserIsNotParticipant() {
        UUID dmId = UUID.randomUUID();
        UUID senderId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        CreateDmMessageRequestDto request = new CreateDmMessageRequestDto("Hello", MessageTypeEnum.TEXT);
        DirectMessageEntity dm = dmEntity(workspaceId, UUID.randomUUID(), UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));

        assertThatThrownBy(() -> service.sendMessage(dmId, senderId, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.dm.notParticipant");

        verify(dmMessageRepository, never()).save(any());
    }

    @Test
    void sendMessageSavesAndReturnsMappedResponse() {
        UUID dmId = UUID.randomUUID();
        UUID senderId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        CreateDmMessageRequestDto request = new CreateDmMessageRequestDto("Hello", MessageTypeEnum.TEXT);
        DirectMessageEntity dm = dmEntity(workspaceId, senderId, UUID.randomUUID());
        DmMessageEntity messageEntity = new DmMessageEntity();
        DmMessageResponseDto expected = new DmMessageResponseDto(
            UUID.randomUUID(), dmId, workspaceId, senderId, UUID.randomUUID(),
            "Hello", MessageTypeEnum.TEXT, false, now, now
        );

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageMapper.toEntity(request)).thenReturn(messageEntity);
        when(dmMessageRepository.save(messageEntity)).thenReturn(messageEntity);
        when(dmMessageMapper.toResponse(messageEntity)).thenReturn(expected);

        DmMessageResponseDto result = service.sendMessage(dmId, senderId, request);

        assertThat(result).isSameAs(expected);
        assertThat(messageEntity.getDirectMessage()).isSameAs(dm);
        assertThat(messageEntity.getSenderId()).isEqualTo(senderId);
        verify(dmMessageRepository).save(messageEntity);
    }

    @Test
    void getMessagesThrowsWhenDmNotFound() {
        UUID dmId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getMessages(dmId, requesterId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.dm.notFound");
    }

    @Test
    void getMessagesThrowsWhenUserIsNotParticipant() {
        UUID dmId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        DirectMessageEntity dm = dmEntity(workspaceId, UUID.randomUUID(), UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));

        assertThatThrownBy(() -> service.getMessages(dmId, requesterId))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.dm.notParticipant");
    }

    @Test
    void getMessagesReturnsMappedMessagesForParticipant() {
        UUID dmId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DirectMessageEntity dm = dmEntity(workspaceId, requesterId, UUID.randomUUID());
        DmMessageEntity messageEntity = new DmMessageEntity();
        DmMessageResponseDto dto = new DmMessageResponseDto(
            UUID.randomUUID(), dmId, workspaceId, requesterId, UUID.randomUUID(),
            "Hello", MessageTypeEnum.TEXT, false, now, now
        );

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageRepository.findByDirectMessage_IdOrderByCreatedAtAsc(dmId)).thenReturn(List.of(messageEntity));
        when(dmMessageMapper.toResponse(messageEntity)).thenReturn(dto);

        List<DmMessageResponseDto> result = service.getMessages(dmId, requesterId);

        assertThat(result).containsExactly(dto);
    }

    @Test
    void editMessageThrowsWhenDmNotFound() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.editMessage(dmId, messageId, userId, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.dm.notFound");

        verify(dmMessageRepository, never()).save(any());
    }

    @Test
    void editMessageThrowsWhenUserIsNotParticipant() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");
        DirectMessageEntity dm = dmEntity(workspaceId, UUID.randomUUID(), UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));

        assertThatThrownBy(() -> service.editMessage(dmId, messageId, userId, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.dm.notParticipant");

        verify(dmMessageRepository, never()).save(any());
    }

    @Test
    void editMessageThrowsWhenMessageNotFound() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");
        DirectMessageEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageRepository.findByIdAndDirectMessage_Id(messageId, dmId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.editMessage(dmId, messageId, userId, request))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.message.notFound");

        verify(dmMessageRepository, never()).save(any());
    }

    @Test
    void editMessageThrowsWhenUserIsNotSender() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited");
        DirectMessageEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        DmMessageEntity existing = new DmMessageEntity();
        existing.setSenderId(UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageRepository.findByIdAndDirectMessage_Id(messageId, dmId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.editMessage(dmId, messageId, userId, request))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.message.edit.forbidden");

        verify(dmMessageRepository, never()).save(any());
    }

    @Test
    void editMessageUpdatesContentAndMarksEdited() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        UpdateMessageRequestDto request = new UpdateMessageRequestDto("Edited content");
        DirectMessageEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        DmMessageEntity existing = new DmMessageEntity();
        existing.setSenderId(userId);
        DmMessageResponseDto expected = new DmMessageResponseDto(
            messageId, dmId, workspaceId, userId, UUID.randomUUID(),
            "Edited content", MessageTypeEnum.TEXT, true, now, now
        );

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageRepository.findByIdAndDirectMessage_Id(messageId, dmId)).thenReturn(Optional.of(existing));
        when(dmMessageRepository.save(existing)).thenReturn(existing);
        when(dmMessageMapper.toResponse(existing)).thenReturn(expected);

        DmMessageResponseDto result = service.editMessage(dmId, messageId, userId, request);

        assertThat(result).isEqualTo(expected);
        assertThat(existing.getEdited()).isTrue();
        verify(dmMessageMapper).updateEntityFromRequest(request, existing);
        verify(dmMessageRepository).save(existing);
    }

    @Test
    void deleteMessageThrowsWhenDmNotFound() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteMessage(dmId, messageId, userId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.dm.notFound");

        verify(dmMessageRepository, never()).delete(any());
    }

    @Test
    void deleteMessageThrowsWhenUserIsNotParticipant() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        DirectMessageEntity dm = dmEntity(workspaceId, UUID.randomUUID(), UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));

        assertThatThrownBy(() -> service.deleteMessage(dmId, messageId, userId))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.dm.notParticipant");

        verify(dmMessageRepository, never()).delete(any());
    }

    @Test
    void deleteMessageThrowsWhenMessageNotFound() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        DirectMessageEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageRepository.findByIdAndDirectMessage_Id(messageId, dmId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteMessage(dmId, messageId, userId))
            .isInstanceOf(NotFoundException.class)
            .hasMessageContaining("error.message.notFound");

        verify(dmMessageRepository, never()).delete(any());
    }

    @Test
    void deleteMessageThrowsWhenUserIsNotSender() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        DirectMessageEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        DmMessageEntity existing = new DmMessageEntity();
        existing.setSenderId(UUID.randomUUID());

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageRepository.findByIdAndDirectMessage_Id(messageId, dmId)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.deleteMessage(dmId, messageId, userId))
            .isInstanceOf(ForbiddenException.class)
            .hasMessageContaining("error.message.delete.forbidden");

        verify(dmMessageRepository, never()).delete(any());
    }

    @Test
    void deleteMessageRemovesMessageAndReturnsMappedResponse() {
        UUID dmId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID workspaceId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        DirectMessageEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        DmMessageEntity existing = new DmMessageEntity();
        existing.setSenderId(userId);
        DmMessageResponseDto expected = new DmMessageResponseDto(
            messageId, dmId, workspaceId, userId, UUID.randomUUID(),
            "Hello", MessageTypeEnum.TEXT, false, now, now
        );

        when(directMessageRepository.findById(dmId)).thenReturn(Optional.of(dm));
        when(dmMessageRepository.findByIdAndDirectMessage_Id(messageId, dmId)).thenReturn(Optional.of(existing));
        when(dmMessageMapper.toResponse(existing)).thenReturn(expected);

        DmMessageResponseDto result = service.deleteMessage(dmId, messageId, userId);

        assertThat(result).isEqualTo(expected);
        verify(dmMessageRepository).delete(existing);
    }

    private DirectMessageEntity dmEntity(UUID workspaceId, UUID user1Id, UUID user2Id) {
        DirectMessageEntity dm = new DirectMessageEntity();
        dm.setWorkspaceId(workspaceId);
        dm.setUser1Id(user1Id);
        dm.setUser2Id(user2Id);
        return dm;
    }
}
