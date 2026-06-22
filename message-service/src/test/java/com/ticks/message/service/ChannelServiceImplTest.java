package com.ticks.message.service;

import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.model.entity.ChannelEntity;
import com.ticks.message.model.entity.ChannelMemberEntity;
import com.ticks.message.model.entity.MessageEntity;
import com.ticks.message.exception.ConflictException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.model.repository.AuditManager;
import com.ticks.message.model.repository.ChannelRepository;
import com.ticks.message.service.impl.ChannelServiceImpl;
import com.ticks.message.util.function.MessageManager;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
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

    @Mock
    private MessageManager messageManager;

    @Mock
    private WorkspaceServiceClient workspaceServiceClient;

    private ChannelServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ChannelServiceImpl(channelRepository, channelMapper, auditManager, messageManager, workspaceServiceClient);
        lenient().when(messageManager.getMessage(anyString())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void getChannelWithMembersDataReturnsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelEntity channel = channelWithMember(workspaceId, channelId, userId);

        ChannelDto expected = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, userId, now, now, Set.of(userId));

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
        ChannelEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), LocalDateTime.now(), LocalDateTime.now()
        );

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(auditManager.audit(any(ChannelEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelRepository.save(any(ChannelEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelMapper.toResponse(any(ChannelEntity.class))).thenReturn(expectedResponse);

        ChannelResponseDto result = service.addChannelMember(workspaceId, channelId, userId);

        assertThat(result).isSameAs(expectedResponse);
        verify(channelRepository).save(channel);
    }

    @Test
    void removeChannelMemberDeletesMembership() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelEntity channel = channelWithMember(workspaceId, channelId, userId);

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(auditManager.audit(any(ChannelEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelRepository.save(any(ChannelEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        service.removeChannelMember(workspaceId, channelId, userId);

        assertThat(channel.getMembers()).isEmpty();
        verify(channelRepository).save(channel);
    }

    @Test
    void removeChannelMemberThrowsWhenNotAMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.removeChannelMember(workspaceId, channelId, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.channel.notMember");

        verify(channelRepository, never()).save(any(ChannelEntity.class));
    }

    @Test
    void createSavesChannelFromDtoAndReturnsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelDto inputDto = new ChannelDto(
                null, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PRIVATE, creatorId, null, null, Set.of(creatorId)
        );

        ChannelEntity mappedEntity = new ChannelEntity();
        mappedEntity.setWorkspaceId(workspaceId);

        ChannelEntity savedEntity = new ChannelEntity();
        savedEntity.setId(channelId);
        savedEntity.setWorkspaceId(workspaceId);
        savedEntity.setName("Engineering");
        savedEntity.setDescription("Team coordination");
        savedEntity.setType(ChannelTypeEnum.PRIVATE);
        savedEntity.setCreatedBy(creatorId);

        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PRIVATE, creatorId, createdAt, createdAt, Set.of(creatorId));

        when(channelRepository.existsByWorkspaceIdAndName(workspaceId, "Engineering")).thenReturn(false);
        when(channelMapper.toEntity(inputDto)).thenReturn(mappedEntity);
        when(auditManager.audit(any(ChannelEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelRepository.save(any(ChannelEntity.class))).thenAnswer(inv -> {
            ChannelEntity ch = inv.getArgument(0);
            ch.setId(channelId);
            ch.setCreatedAt(createdAt);
            ch.setUpdatedAt(createdAt);
            return ch;
        });
        when(channelMapper.toDto(any(ChannelEntity.class))).thenReturn(expectedDto);

        ChannelDto result = service.create(inputDto);

        assertThat(result).isSameAs(expectedDto);
        verify(channelMapper).toEntity(inputDto);
        verify(auditManager).audit(any(ChannelEntity.class));
        verify(channelRepository).save(any(ChannelEntity.class));
    }

    @Test
    void createThrowsWhenChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        ChannelDto inputDto = new ChannelDto(
                null, workspaceId, "Engineering", null,
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of()
        );

        when(channelRepository.existsByWorkspaceIdAndName(workspaceId, "Engineering")).thenReturn(true);

        assertThatThrownBy(() -> service.create(inputDto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.channel.nameExists");

        verify(channelRepository, never()).save(any(ChannelEntity.class));
        verify(auditManager, never()).audit(any(ChannelEntity.class));
    }

    @Test
    void getReturnsDtoWhenChannelExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelEntity channel = channelWithMember(workspaceId, channelId, userId);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, userId, LocalDateTime.now(), LocalDateTime.now(), Set.of(userId));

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
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.channel.notFound");
    }

    @Test
    void getAllReturnsDtosInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID firstChannelId = UUID.randomUUID();
        UUID secondChannelId = UUID.randomUUID();
        ChannelEntity firstChannel = channelWithMember(workspaceId, firstChannelId, UUID.randomUUID());
        ChannelEntity secondChannel = channelWithMember(workspaceId, secondChannelId, UUID.randomUUID());
        ChannelDto firstDto = new ChannelDto(firstChannelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());
        ChannelDto secondDto = new ChannelDto(secondChannelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());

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
        ChannelEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        channel.setType(ChannelTypeEnum.PUBLIC);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());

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
        ChannelEntity channel = channelWithMember(workspaceId, channelId, userId);
        channel.setType(ChannelTypeEnum.PRIVATE);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PRIVATE, userId, null, null, Set.of(userId));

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
        ChannelEntity channel = channelWithMember(workspaceId, channelId, memberId);
        channel.setType(ChannelTypeEnum.PRIVATE);

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.getVisible(workspaceId, channelId, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.channel.notFound");
    }

    @Test
    void getAllVisibleReturnsPublicAndMemberPrivateChannelsAsDtos() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ChannelEntity publicChannel = channelWithMember(workspaceId, UUID.randomUUID(), UUID.randomUUID());
        publicChannel.setType(ChannelTypeEnum.PUBLIC);
        ChannelEntity privateChannelForUser = channelWithMember(workspaceId, UUID.randomUUID(), userId);
        privateChannelForUser.setType(ChannelTypeEnum.PRIVATE);
        ChannelEntity hiddenPrivateChannel = channelWithMember(workspaceId, UUID.randomUUID(), UUID.randomUUID());
        hiddenPrivateChannel.setType(ChannelTypeEnum.PRIVATE);

        ChannelDto publicDto = new ChannelDto(publicChannel.getId(), workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());
        ChannelDto privateDto = new ChannelDto(privateChannelForUser.getId(), workspaceId, "Engineering", "Team coordination",
                ChannelTypeEnum.PRIVATE, userId, null, null, Set.of(userId));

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
        ChannelEntity channel = channelWithMember(workspaceId, channelId, userId);
        ChannelDto inputDto = new ChannelDto(
                channelId, workspaceId, "Product", "Product planning",
                ChannelTypeEnum.PRIVATE, userId, null, null, Set.of(userId)
        );
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Product", "Product planning",
                ChannelTypeEnum.PRIVATE, userId, null, null, Set.of(userId));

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
        assertThat(channel.getType()).isEqualTo(ChannelTypeEnum.PRIVATE);
        verify(auditManager).audit(channel);
        verify(channelRepository).save(channel);
    }

    @Test
    void updateThrowsWhenNewChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ChannelDto inputDto = new ChannelDto(
                channelId, workspaceId, "Product", "Product planning",
                ChannelTypeEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of()
        );

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channelWithMember(workspaceId, channelId, UUID.randomUUID())));
        when(channelRepository.existsByWorkspaceIdAndNameAndIdNot(workspaceId, "Product", channelId))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(workspaceId, channelId, inputDto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.channel.nameExists");

        verify(channelRepository, never()).save(any(ChannelEntity.class));
        verify(auditManager, never()).audit(any(ChannelEntity.class));
    }

    @Test
    void deleteSoftDeletesChannelAndMessages() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ChannelEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        MessageEntity firstMessage = messageInChannel(channel, UUID.randomUUID());
        MessageEntity secondMessage = messageInChannel(channel, UUID.randomUUID());
        channel.getMessages().add(firstMessage);
        channel.getMessages().add(secondMessage);

        when(channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(auditManager.audit(any(ChannelEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(auditManager.audit(any(MessageEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));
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
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.channel.notFound");

        verify(channelRepository, never()).save(any(ChannelEntity.class));
        verify(auditManager, never()).audit(any(ChannelEntity.class));
        verify(auditManager, never()).audit(any(MessageEntity.class));
    }

    private ChannelEntity channelWithMember(UUID workspaceId, UUID channelId, UUID userId) {
        ChannelEntity channel = new ChannelEntity();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setName("Engineering");
        channel.setDescription("Team coordination");
        channel.setType(ChannelTypeEnum.PUBLIC);
        channel.setCreatedBy(userId);

        ChannelMemberEntity member = new ChannelMemberEntity();
        member.setChannel(channel);
        member.setUserId(userId);
        channel.getMembers().add(member);

        return channel;
    }

    private MessageEntity messageInChannel(ChannelEntity channel, UUID userId) {
        MessageEntity message = new MessageEntity();
        message.setChannel(channel);
        message.setUserId(userId);
        message.setContent("Hello");
        return message;
    }
}
