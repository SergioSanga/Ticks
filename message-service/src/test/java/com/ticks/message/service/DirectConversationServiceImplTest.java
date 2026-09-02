package com.ticks.message.service;

import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.ConversationResponseDto;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.mapper.ConversationMapper;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.service.impl.DirectConversationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DirectConversationServiceImplTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ConversationMapper conversationMapper;

    private DirectConversationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DirectConversationServiceImpl(conversationRepository, conversationMapper);
    }

    @Test
    void openConversationReturnsExistingDm() {
        UUID workspaceId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationEntity existing = dmEntity(workspaceId, requesterId, targetUserId);
        ConversationResponseDto expected = new ConversationResponseDto(
                UUID.randomUUID(), workspaceId, Set.of(requesterId, targetUserId), now, now, false);

        when(conversationRepository.findByWorkspaceIdAndTypeAndDirectKeyAndDeletedFalse(
                workspaceId, ConversationTypeEnum.DIRECT, directKey(requesterId, targetUserId)))
            .thenReturn(Optional.of(existing));
        when(conversationMapper.toResponse(existing, requesterId)).thenReturn(expected);

        ConversationResponseDto result = service.openConversation(workspaceId, requesterId, targetUserId);

        assertThat(result).isSameAs(expected);
        verify(conversationRepository, never()).save(any());
    }

    @Test
    void openConversationCreatesNewDmWhenNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationResponseDto expected = new ConversationResponseDto(
            UUID.randomUUID(), workspaceId, Set.of(requesterId, targetUserId), now, now, false);

        when(conversationRepository.findByWorkspaceIdAndTypeAndDirectKeyAndDeletedFalse(
                workspaceId, ConversationTypeEnum.DIRECT, directKey(requesterId, targetUserId)))
            .thenReturn(Optional.empty());
        when(conversationRepository.save(any(ConversationEntity.class)))
            .thenAnswer(inv -> inv.getArgument(0));
        when(conversationMapper.toResponse(any(ConversationEntity.class), eq(requesterId))).thenReturn(expected);

        ConversationResponseDto result = service.openConversation(workspaceId, requesterId, targetUserId);

        assertThat(result).isSameAs(expected);
        verify(conversationRepository).save(any(ConversationEntity.class));
    }

    @Test
    void openConversationOrdersDirectKeyDeterministically() {
        UUID workspaceId = UUID.randomUUID();
        UUID userA = UUID.fromString("00000000-0000-0000-0000-000000000001");
        UUID userB = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff");
        LocalDateTime now = LocalDateTime.now();

        when(conversationRepository.findByWorkspaceIdAndTypeAndDirectKeyAndDeletedFalse(
                workspaceId, ConversationTypeEnum.DIRECT, directKey(userA, userB)))
                .thenReturn(Optional.empty());
        when(conversationRepository.save(any(ConversationEntity.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(conversationMapper.toResponse(any(), eq(userA))).thenReturn(
                new ConversationResponseDto(UUID.randomUUID(), workspaceId, Set.of(userA, userB), now, now, false)
        );

        service.openConversation(workspaceId, userA, userB);

        ArgumentCaptor<ConversationEntity> captor = ArgumentCaptor.forClass(ConversationEntity.class);
        verify(conversationRepository).save(captor.capture());
        ConversationEntity saved = captor.getValue();

        assertThat(saved.getDirectKey()).isEqualTo(directKey(userA, userB));
        assertThat(saved.getMembers()).extracting(ConversationMemberEntity::getUserId)
                .containsExactlyInAnyOrder(userA, userB);
    }

    @Test
    void getConversationsReturnsMappedList() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        ConversationResponseDto dto = new ConversationResponseDto(
                UUID.randomUUID(), workspaceId, Set.of(userId, UUID.randomUUID()), now, now, false);

        when(conversationRepository.findAllByWorkspaceIdAndTypeAndMemberUserId(workspaceId, ConversationTypeEnum.DIRECT, userId))
            .thenReturn(List.of(dm));
        when(conversationMapper.toResponse(dm, userId)).thenReturn(dto);

        List<ConversationResponseDto> result = service.getConversations(workspaceId, userId);

        assertThat(result).containsExactly(dto);
    }

    @Test
    void setPinnedUpdatesMemberFlagAndReturnsMappedDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        ConversationResponseDto dto = new ConversationResponseDto(
            UUID.randomUUID(), workspaceId, Set.of(userId, UUID.randomUUID()), LocalDateTime.now(), LocalDateTime.now(), true);

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(dm.getId(), workspaceId))
            .thenReturn(Optional.of(dm));
        when(conversationMapper.toResponse(dm, userId)).thenReturn(dto);

        ConversationResponseDto result = service.setPinned(workspaceId, dm.getId(), userId, true);

        ConversationMemberEntity member = dm.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .orElseThrow();
        assertThat(member.getPinned()).isTrue();
        verify(conversationRepository).save(dm);
        assertThat(result).isSameAs(dto);
    }

    @Test
    void setPinnedUnpinsAndReturnsMappedDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity dm = dmEntity(workspaceId, userId, UUID.randomUUID());
        ConversationResponseDto dto = new ConversationResponseDto(
            UUID.randomUUID(), workspaceId, Set.of(userId, UUID.randomUUID()), LocalDateTime.now(), LocalDateTime.now(), false);

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(dm.getId(), workspaceId))
            .thenReturn(Optional.of(dm));
        when(conversationMapper.toResponse(dm, userId)).thenReturn(dto);

        ConversationResponseDto result = service.setPinned(workspaceId, dm.getId(), userId, false);

        ConversationMemberEntity member = dm.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .orElseThrow();
        assertThat(member.getPinned()).isFalse();
        verify(conversationRepository).save(dm);
        assertThat(result).isSameAs(dto);
    }

    @Test
    void setPinnedThrowsWhenConversationNotFound() {
        UUID workspaceId = UUID.randomUUID();
        UUID conversationId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(conversationId, workspaceId))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setPinned(workspaceId, conversationId, userId, true))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void setPinnedThrowsWhenUserIsNotParticipant() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity dm = dmEntity(workspaceId, UUID.randomUUID(), UUID.randomUUID());

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(dm.getId(), workspaceId))
            .thenReturn(Optional.of(dm));

        assertThatThrownBy(() -> service.setPinned(workspaceId, dm.getId(), userId, true))
                .isInstanceOf(NotFoundException.class);
    }

    private ConversationEntity dmEntity(UUID workspaceId, UUID user1Id, UUID user2Id) {
        ConversationEntity dm = new ConversationEntity();
        dm.setWorkspaceId(workspaceId);
        dm.setType(ConversationTypeEnum.DIRECT);
        dm.setDirectKey(directKey(user1Id, user2Id));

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

    private String directKey(UUID userA, UUID userB) {
        return userA.toString().compareTo(userB.toString()) < 0
                ? userA + ":" + userB
                : userB + ":" + userA;
    }
}
