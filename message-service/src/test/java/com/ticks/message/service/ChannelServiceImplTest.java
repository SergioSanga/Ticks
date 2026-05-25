package com.ticks.message.service;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
import com.ticks.message.entity.Message;
import com.ticks.message.exception.ChannelNotFoundException;
import com.ticks.message.exception.DuplicateChannelNameException;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.repository.AuditManager;
import com.ticks.message.repository.ChannelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChannelServiceImplTest {

    @Mock
    private ChannelRepository channelRepository;

    @Mock
    private ChannelMapper channelMapper;

    @Mock
    private AuditManager auditManager;

    private ChannelServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ChannelServiceImpl(channelRepository, channelMapper, auditManager);
    }

    @Test
    void createSavesChannelWithCreatorMemberAndReturnsMappedResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "  Engineering  ",
                "Team coordination",
                Channel.ChannelType.PRIVATE
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PRIVATE,
                creatorId,
                createdAt,
                createdAt
        );

        when(channelRepository.existsByWorkspaceIdAndName(workspaceId, "Engineering"))
                .thenReturn(false);
        when(auditManager.audit(any(Channel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(channelRepository.save(any(Channel.class))).thenAnswer(invocation -> {
            Channel channel = invocation.getArgument(0);
            channel.setId(channelId);
            channel.setCreatedAt(createdAt);
            channel.setUpdatedAt(createdAt);
            return channel;
        });
        when(channelMapper.toResponse(any(Channel.class))).thenReturn(expectedResponse);

        ChannelResponseDto response = service.create(workspaceId, creatorId, request);

        assertThat(response).isSameAs(expectedResponse);

        ArgumentCaptor<Channel> channelCaptor = ArgumentCaptor.forClass(Channel.class);
        verify(auditManager).audit(channelCaptor.capture());
        verify(channelRepository).save(channelCaptor.getValue());
        verify(channelMapper).toResponse(channelCaptor.getValue());

        Channel savedChannel = channelCaptor.getValue();
        assertThat(savedChannel.getWorkspaceId()).isEqualTo(workspaceId);
        assertThat(savedChannel.getName()).isEqualTo("Engineering");
        assertThat(savedChannel.getDescription()).isEqualTo("Team coordination");
        assertThat(savedChannel.getType()).isEqualTo(Channel.ChannelType.PRIVATE);
        assertThat(savedChannel.getCreatedBy()).isEqualTo(creatorId);
        assertThat(savedChannel.getMembers()).hasSize(1);

        ChannelMember creatorMember = savedChannel.getMembers().iterator().next();
        assertThat(creatorMember.getChannel()).isSameAs(savedChannel);
        assertThat(creatorMember.getUserId()).isEqualTo(creatorId);
    }

    @Test
    void createThrowsWhenChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto(
                "  Engineering  ",
                "Team coordination",
                Channel.ChannelType.PUBLIC
        );

        when(channelRepository.existsByWorkspaceIdAndName(workspaceId, "Engineering"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(workspaceId, creatorId, request))
                .isInstanceOf(DuplicateChannelNameException.class)
                .hasMessageContaining("Channel name already exists");

        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
        verify(channelMapper, never()).toResponse(any(Channel.class));
    }

    @Test
    void getReturnsMappedChannelWhenChannelExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        Channel channel = channelWithMember(workspaceId, channelId, creatorId);
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Engineering",
                "Team coordination",
                Channel.ChannelType.PUBLIC,
                creatorId,
                createdAt,
                createdAt
        );

        when(channelRepository.findByIdAndWorkspaceIdAndIsRemovedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelMapper.toResponse(channel)).thenReturn(expectedResponse);

        ChannelResponseDto response = service.get(workspaceId, channelId);

        assertThat(response).isSameAs(expectedResponse);
        verify(channelMapper).toResponse(channel);
    }

    @Test
    void getThrowsWhenChannelDoesNotExistOrIsRemoved() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        when(channelRepository.findByIdAndWorkspaceIdAndIsRemovedFalse(channelId, workspaceId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(workspaceId, channelId))
                .isInstanceOf(ChannelNotFoundException.class)
                .hasMessageContaining("Channel not found");

        verify(channelMapper, never()).toResponse(any(Channel.class));
    }

    @Test
    void updateChangesChannelWhenUserIsWorkspaceAdmin() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        Channel channel = channelWithMember(workspaceId, channelId, adminId);
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto(
                "  Product  ",
                "Product planning",
                Channel.ChannelType.PRIVATE
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Product",
                "Product planning",
                Channel.ChannelType.PRIVATE,
                adminId,
                updatedAt,
                updatedAt
        );

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.of(channel));
        when(channelRepository.existsByWorkspaceIdAndNameIgnoreCaseAndIdNot(workspaceId, "Product", channelId))
                .thenReturn(false);
        when(auditManager.audit(channel)).thenReturn(channel);
        when(channelRepository.save(channel)).thenReturn(channel);
        when(channelMapper.toResponse(channel)).thenReturn(expectedResponse);

        ChannelResponseDto response = service.update(workspaceId, channelId, adminId, "ADMIN", request);

        assertThat(response).isSameAs(expectedResponse);
        assertThat(channel.getName()).isEqualTo("Product");
        assertThat(channel.getDescription()).isEqualTo("Product planning");
        assertThat(channel.getType()).isEqualTo(Channel.ChannelType.PRIVATE);
        verify(auditManager).audit(channel);
        verify(channelRepository).save(channel);
        verify(channelMapper).toResponse(channel);
    }

    @Test
    void updateAllowsWorkspaceAdminRoleHeader() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto(
                "Product",
                "Product planning",
                Channel.ChannelType.PUBLIC
        );
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId,
                workspaceId,
                "Product",
                "Product planning",
                Channel.ChannelType.PUBLIC,
                channel.getCreatedBy(),
                null,
                null
        );

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.of(channel));
        when(channelRepository.existsByWorkspaceIdAndNameIgnoreCaseAndIdNot(workspaceId, "Product", channelId))
                .thenReturn(false);
        when(auditManager.audit(channel)).thenReturn(channel);
        when(channelRepository.save(channel)).thenReturn(channel);
        when(channelMapper.toResponse(channel)).thenReturn(expectedResponse);

        ChannelResponseDto response = service.update(workspaceId, channelId, userId, "WORKSPACE_ADMIN", request);

        assertThat(response).isSameAs(expectedResponse);
        verify(channelRepository).save(channel);
    }

    @Test
    void updateThrowsWhenWorkspaceRoleIsNotAdmin() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, memberId);
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto(
                "Product",
                "Product planning",
                Channel.ChannelType.PUBLIC
        );

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.update(workspaceId, channelId, memberId, "MEMBER", request))
                .isInstanceOf(ForbiddenChannelOperationException.class)
                .hasMessageContaining("permission");

        verify(channelRepository, never()).existsByWorkspaceIdAndNameIgnoreCaseAndIdNot(any(), any(), any());
        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
        verify(channelMapper, never()).toResponse(any(Channel.class));
    }

    @Test
    void updateThrowsWhenNewChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, adminId);
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto(
                "Product",
                "Product planning",
                Channel.ChannelType.PUBLIC
        );

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.of(channel));
        when(channelRepository.existsByWorkspaceIdAndNameIgnoreCaseAndIdNot(workspaceId, "Product", channelId))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(workspaceId, channelId, adminId, "ADMIN", request))
                .isInstanceOf(DuplicateChannelNameException.class)
                .hasMessageContaining("Channel name already exists");

        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
        verify(channelMapper, never()).toResponse(any(Channel.class));
    }

    @Test
    void updateThrowsWhenChannelDoesNotExistInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto(
                "Product",
                "Product planning",
                Channel.ChannelType.PUBLIC
        );

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(workspaceId, channelId, userId, "ADMIN", request))
                .isInstanceOf(ChannelNotFoundException.class)
                .hasMessageContaining("Channel not found");

        verify(channelRepository, never()).save(any(Channel.class));
    }

    @Test
    void deleteSoftDeletesChannelAndMessagesWhenUserIsWorkspaceAdmin() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, adminId);
        Message firstMessage = messageInChannel(channel, UUID.randomUUID());
        Message secondMessage = messageInChannel(channel, UUID.randomUUID());
        channel.getMessages().add(firstMessage);
        channel.getMessages().add(secondMessage);

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.of(channel));
        when(auditManager.audit(any(Channel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(auditManager.audit(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(channelRepository.save(channel)).thenReturn(channel);

        service.delete(workspaceId, channelId, adminId, "ADMIN");

        assertThat(channel.getIsRemoved()).isTrue();
        assertThat(firstMessage.getIsDeleted()).isTrue();
        assertThat(firstMessage.getIsRemoved()).isTrue();
        assertThat(secondMessage.getIsDeleted()).isTrue();
        assertThat(secondMessage.getIsRemoved()).isTrue();
        verify(auditManager).audit(channel);
        verify(auditManager).audit(firstMessage);
        verify(auditManager).audit(secondMessage);
        verify(channelRepository).save(channel);
    }

    @Test
    void deleteThrowsWhenWorkspaceRoleIsNotAdmin() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, memberId);

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.delete(workspaceId, channelId, memberId, "MEMBER"))
                .isInstanceOf(ForbiddenChannelOperationException.class)
                .hasMessageContaining("permission");

        assertThat(channel.getIsRemoved()).isFalse();
        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
        verify(auditManager, never()).audit(any(Message.class));
    }

    @Test
    void deleteThrowsWhenChannelDoesNotExistInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(workspaceId, channelId, userId, "ADMIN"))
                .isInstanceOf(ChannelNotFoundException.class)
                .hasMessageContaining("Channel not found");

        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
        verify(auditManager, never()).audit(any(Message.class));
    }

    private Channel channelWithMember(UUID workspaceId, UUID channelId, UUID userId) {
        Channel channel = new Channel();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setName("Engineering");
        channel.setDescription("Team coordination");
        channel.setType(Channel.ChannelType.PUBLIC);
        channel.setCreatedBy(userId);

        ChannelMember member = new ChannelMember();
        member.setChannel(channel);
        member.setUserId(userId);
        channel.getMembers().add(member);

        return channel;
    }

    private Message messageInChannel(Channel channel, UUID userId) {
        Message message = new Message();
        message.setChannel(channel);
        message.setUserId(userId);
        message.setContent("Hello");
        return message;
    }
}
