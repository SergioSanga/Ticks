package com.ticks.message.service;

import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
import com.ticks.message.entity.Message;
import com.ticks.message.exception.ChannelNotFoundException;
import com.ticks.message.exception.DuplicateChannelNameException;
import com.ticks.message.exception.NotChannelMemberException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.repository.AuditManager;
import com.ticks.message.repository.ChannelRepository;
import com.ticks.message.service.impl.ChannelServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
    void getChannelWithMembersDataReturnsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        Channel channel = channelWithMember(workspaceId, channelId, userId);

        ChannelDto expected = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, userId, now, now, Set.of(userId));

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelMapper.toDto(channel)).thenReturn(expected);

        ChannelDto result = service.getChannelWithMembersData(workspaceId, channelId);

        assertThat(result).isSameAs(expected);
    }

    @Test
    void addChannelMemberPersistsAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), LocalDateTime.now(), LocalDateTime.now()
        );

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(auditManager.audit(any(Channel.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelRepository.save(any(Channel.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelMapper.toResponse(any(Channel.class))).thenReturn(expectedResponse);

        ChannelResponseDto result = service.addChannelMember(workspaceId, channelId, userId);

        assertThat(result).isSameAs(expectedResponse);
        verify(channelRepository).save(channel);
    }

    @Test
    void removeChannelMemberDeletesMembership() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, userId);

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(auditManager.audit(any(Channel.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelRepository.save(any(Channel.class))).thenAnswer(inv -> inv.getArgument(0));

        service.removeChannelMember(workspaceId, channelId, userId);

        assertThat(channel.getMembers()).isEmpty();
        verify(channelRepository).save(channel);
    }

    @Test
    void removeChannelMemberThrowsWhenNotAMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.removeChannelMember(workspaceId, channelId, userId))
                .isInstanceOf(NotChannelMemberException.class)
                .hasMessageContaining("not a member");

        verify(channelRepository, never()).save(any(Channel.class));
    }

    @Test
    void createSavesChannelFromDtoAndReturnsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelDto inputDto = new ChannelDto(
                null, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PRIVATE, creatorId, null, null, Set.of(creatorId)
        );

        Channel mappedEntity = new Channel();
        mappedEntity.setWorkspaceId(workspaceId);

        Channel savedEntity = new Channel();
        savedEntity.setId(channelId);
        savedEntity.setWorkspaceId(workspaceId);
        savedEntity.setName("Engineering");
        savedEntity.setDescription("Team coordination");
        savedEntity.setType(Channel.ChannelType.PRIVATE);
        savedEntity.setCreatedBy(creatorId);

        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PRIVATE, creatorId, createdAt, createdAt, Set.of(creatorId));

        when(channelRepository.existsByWorkspaceIdAndName(workspaceId, "Engineering")).thenReturn(false);
        when(channelMapper.toEntity(inputDto)).thenReturn(mappedEntity);
        when(auditManager.audit(any(Channel.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelRepository.save(any(Channel.class))).thenAnswer(inv -> {
            Channel ch = inv.getArgument(0);
            ch.setId(channelId);
            ch.setCreatedAt(createdAt);
            ch.setUpdatedAt(createdAt);
            return ch;
        });
        when(channelMapper.toDto(any(Channel.class))).thenReturn(expectedDto);

        ChannelDto result = service.create(inputDto);

        assertThat(result).isSameAs(expectedDto);
        verify(channelMapper).toEntity(inputDto);
        verify(auditManager).audit(any(Channel.class));
        verify(channelRepository).save(any(Channel.class));
    }

    @Test
    void createThrowsWhenChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        ChannelDto inputDto = new ChannelDto(
                null, workspaceId, "Engineering", null,
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), null, null, Set.of()
        );

        when(channelRepository.existsByWorkspaceIdAndName(workspaceId, "Engineering")).thenReturn(true);

        assertThatThrownBy(() -> service.create(inputDto))
                .isInstanceOf(DuplicateChannelNameException.class)
                .hasMessageContaining("Channel name already exists");

        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
    }

    @Test
    void getReturnsDtoWhenChannelExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, userId);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, userId, LocalDateTime.now(), LocalDateTime.now(), Set.of(userId));

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelMapper.toDto(channel)).thenReturn(expectedDto);

        ChannelDto result = service.get(workspaceId, channelId);

        assertThat(result).isSameAs(expectedDto);
    }

    @Test
    void getThrowsWhenChannelDoesNotExistOrIsRemoved() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(workspaceId, channelId))
                .isInstanceOf(ChannelNotFoundException.class)
                .hasMessageContaining("Channel not found");
    }

    @Test
    void getAllReturnsDtosInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID firstChannelId = UUID.randomUUID();
        UUID secondChannelId = UUID.randomUUID();
        Channel firstChannel = channelWithMember(workspaceId, firstChannelId, UUID.randomUUID());
        Channel secondChannel = channelWithMember(workspaceId, secondChannelId, UUID.randomUUID());
        ChannelDto firstDto = new ChannelDto(firstChannelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), null, null, Set.of());
        ChannelDto secondDto = new ChannelDto(secondChannelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), null, null, Set.of());

        when(channelRepository.findAllByWorkspaceIdAndDeletedFalse(workspaceId))
                .thenReturn(List.of(firstChannel, secondChannel));
        when(channelMapper.toDto(List.of(firstChannel, secondChannel))).thenReturn(List.of(firstDto, secondDto));

        List<ChannelDto> result = service.getAll(workspaceId);

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void getVisibleReturnsPublicChannelAsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        channel.setType(Channel.ChannelType.PUBLIC);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), null, null, Set.of());

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelMapper.toDto(channel)).thenReturn(expectedDto);

        ChannelDto result = service.getVisible(workspaceId, channelId, userId);

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void getVisibleReturnsPrivateChannelOnlyForMembers() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, userId);
        channel.setType(Channel.ChannelType.PRIVATE);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PRIVATE, userId, null, null, Set.of(userId));

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelMapper.toDto(channel)).thenReturn(expectedDto);

        ChannelDto result = service.getVisible(workspaceId, channelId, userId);

        assertThat(result).isEqualTo(expectedDto);
    }

    @Test
    void getVisibleThrowsWhenPrivateChannelIsNotMembershipVisible() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, memberId);
        channel.setType(Channel.ChannelType.PRIVATE);

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.getVisible(workspaceId, channelId, userId))
                .isInstanceOf(ChannelNotFoundException.class)
                .hasMessageContaining("Channel not found");
    }

    @Test
    void getAllVisibleReturnsPublicAndMemberPrivateChannelsAsDtos() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel publicChannel = channelWithMember(workspaceId, UUID.randomUUID(), UUID.randomUUID());
        publicChannel.setType(Channel.ChannelType.PUBLIC);
        Channel privateChannelForUser = channelWithMember(workspaceId, UUID.randomUUID(), userId);
        privateChannelForUser.setType(Channel.ChannelType.PRIVATE);
        Channel hiddenPrivateChannel = channelWithMember(workspaceId, UUID.randomUUID(), UUID.randomUUID());
        hiddenPrivateChannel.setType(Channel.ChannelType.PRIVATE);

        ChannelDto publicDto = new ChannelDto(publicChannel.getId(), workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), null, null, Set.of());
        ChannelDto privateDto = new ChannelDto(privateChannelForUser.getId(), workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PRIVATE, userId, null, null, Set.of(userId));

        when(channelRepository.findAllByWorkspaceIdAndDeletedFalse(workspaceId))
                .thenReturn(List.of(publicChannel, privateChannelForUser, hiddenPrivateChannel));
        when(channelMapper.toDto(publicChannel)).thenReturn(publicDto);
        when(channelMapper.toDto(privateChannelForUser)).thenReturn(privateDto);

        List<ChannelDto> result = service.getAllVisible(workspaceId, userId);

        assertThat(result).containsExactly(publicDto, privateDto);
    }

    @Test
    void updateAppliesFieldsFromDtoAndReturnsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, userId);
        ChannelDto inputDto = new ChannelDto(
                channelId, workspaceId, "Product", "Product planning",
                Channel.ChannelType.PRIVATE, userId, null, null, Set.of(userId)
        );
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Product", "Product planning",
                Channel.ChannelType.PRIVATE, userId, null, null, Set.of(userId));

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelRepository.existsByWorkspaceIdAndNameAndIdNot(workspaceId, "Product", channelId))
                .thenReturn(false);
        when(auditManager.audit(channel)).thenReturn(channel);
        when(channelRepository.save(channel)).thenReturn(channel);
        when(channelMapper.toDto(channel)).thenReturn(expectedDto);

        ChannelDto result = service.update(workspaceId, channelId, inputDto);

        assertThat(result).isSameAs(expectedDto);
        assertThat(channel.getName()).isEqualTo("Product");
        assertThat(channel.getDescription()).isEqualTo("Product planning");
        assertThat(channel.getType()).isEqualTo(Channel.ChannelType.PRIVATE);
        verify(auditManager).audit(channel);
        verify(channelRepository).save(channel);
    }

    @Test
    void updateThrowsWhenNewChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ChannelDto inputDto = new ChannelDto(
                channelId, workspaceId, "Product", "Product planning",
                Channel.ChannelType.PUBLIC, UUID.randomUUID(), null, null, Set.of()
        );

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channelWithMember(workspaceId, channelId, UUID.randomUUID())));
        when(channelRepository.existsByWorkspaceIdAndNameAndIdNot(workspaceId, "Product", channelId))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(workspaceId, channelId, inputDto))
                .isInstanceOf(DuplicateChannelNameException.class)
                .hasMessageContaining("Channel name already exists");

        verify(channelRepository, never()).save(any(Channel.class));
        verify(auditManager, never()).audit(any(Channel.class));
    }

    @Test
    void deleteSoftDeletesChannelAndMessages() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        Channel channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        Message firstMessage = messageInChannel(channel, UUID.randomUUID());
        Message secondMessage = messageInChannel(channel, UUID.randomUUID());
        channel.getMessages().add(firstMessage);
        channel.getMessages().add(secondMessage);

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(auditManager.audit(any(Channel.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(auditManager.audit(any(Message.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(channelRepository.save(channel)).thenReturn(channel);

        service.delete(workspaceId, channelId);

        assertThat(channel.getDeleted()).isTrue();
        assertThat(firstMessage.getContentDeleted()).isTrue();
        assertThat(firstMessage.getDeleted()).isTrue();
        assertThat(secondMessage.getContentDeleted()).isTrue();
        assertThat(secondMessage.getDeleted()).isTrue();
        verify(auditManager).audit(channel);
        verify(auditManager).audit(firstMessage);
        verify(auditManager).audit(secondMessage);
        verify(channelRepository).save(channel);
    }

    @Test
    void deleteThrowsWhenChannelDoesNotExistInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(workspaceId, channelId))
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
