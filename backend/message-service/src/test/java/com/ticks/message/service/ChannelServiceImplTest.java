package com.ticks.message.service;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.WorkspaceRoleEnum;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.exception.ConflictException;
import com.ticks.message.exception.DownstreamServiceException;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.repository.ConversationRepository;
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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChannelServiceImplTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private ChannelMapper channelMapper;

    @Mock
    private WorkspaceServiceClient workspaceServiceClient;

    @Mock
    private ConversationAccessGuard conversationAccessGuard;

    private ChannelServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ChannelServiceImpl(conversationRepository, channelMapper, workspaceServiceClient, conversationAccessGuard);
    }

    @Test
    void getChannelWithMembersDataReturnsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ConversationEntity channel = channelWithMember(workspaceId, channelId, userId);

        ChannelDto expected = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, userId, now, now, Set.of(userId));

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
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
        ConversationEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        ChannelResponseDto expectedResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), LocalDateTime.now(), LocalDateTime.now()
        );

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(conversationRepository.save(any(ConversationEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelMapper.toResponse(any(ConversationEntity.class))).thenReturn(expectedResponse);

        ChannelResponseDto result = service.addChannelMember(workspaceId, channelId, userId);

        assertThat(result).isSameAs(expectedResponse);
        verify(conversationRepository).save(channel);
    }

    @Test
    void removeChannelMemberDeletesMembership() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity channel = channelWithMember(workspaceId, channelId, userId);

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(conversationRepository.save(any(ConversationEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        service.removeChannelMember(workspaceId, channelId, userId);

        assertThat(channel.getMembers()).isEmpty();
        verify(conversationRepository).save(channel);
    }

    @Test
    void removeChannelMemberThrowsWhenNotAMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));

        assertThatThrownBy(() -> service.removeChannelMember(workspaceId, channelId, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.channel.notMember");

        verify(conversationRepository, never()).save(any(ConversationEntity.class));
    }

    @Test
    void createSavesChannelFromDtoAndReturnsDto() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelDto inputDto = new ChannelDto(
                null, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PRIVATE, creatorId, null, null, Set.of(creatorId)
        );

        ConversationEntity mappedEntity = new ConversationEntity();
        mappedEntity.setWorkspaceId(workspaceId);

        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PRIVATE, creatorId, createdAt, createdAt, Set.of(creatorId));

        when(conversationRepository.existsByWorkspaceIdAndTypeAndNameAndDeletedFalse(workspaceId, ConversationTypeEnum.CHANNEL, "Engineering")).thenReturn(false);
        when(channelMapper.toEntity(inputDto)).thenReturn(mappedEntity);
        when(conversationRepository.save(any(ConversationEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(channelMapper.toDto(any(ConversationEntity.class))).thenReturn(expectedDto);

        ChannelDto result = service.create(inputDto);

        assertThat(result).isSameAs(expectedDto);
        verify(channelMapper).toEntity(inputDto);
        verify(conversationRepository).save(any(ConversationEntity.class));
    }

    @Test
    void createThrowsWhenChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        ChannelDto inputDto = new ChannelDto(
                null, workspaceId, "Engineering", null,
                ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of()
        );

        when(conversationRepository.existsByWorkspaceIdAndTypeAndNameAndDeletedFalse(workspaceId, ConversationTypeEnum.CHANNEL, "Engineering")).thenReturn(true);

        assertThatThrownBy(() -> service.create(inputDto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.channel.nameExists");

        verify(conversationRepository, never()).save(any(ConversationEntity.class));
    }

    @Test
    void getReturnsDtoWhenChannelExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity channel = channelWithMember(workspaceId, channelId, userId);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, userId, LocalDateTime.now(), LocalDateTime.now(), Set.of(userId));

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelMapper.toDto(channel)).thenReturn(expectedDto);

        ChannelDto result = service.get(workspaceId, channelId);

        assertThat(result).isSameAs(expectedDto);
    }

    @Test
    void getThrowsWhenChannelDoesNotExistOrIsRemoved() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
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
        ConversationEntity firstChannel = channelWithMember(workspaceId, firstChannelId, UUID.randomUUID());
        ConversationEntity secondChannel = channelWithMember(workspaceId, secondChannelId, UUID.randomUUID());
        ChannelDto firstDto = new ChannelDto(firstChannelId, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());
        ChannelDto secondDto = new ChannelDto(secondChannelId, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());

        when(conversationRepository.findAllByWorkspaceIdAndTypeAndDeletedFalse(workspaceId, ConversationTypeEnum.CHANNEL))
                .thenReturn(List.of(firstChannel, secondChannel));
        when(channelMapper.toDto(List.of(firstChannel, secondChannel))).thenReturn(List.of(firstDto, secondDto));

        List<ChannelDto> result = service.getAll(workspaceId);

        assertThat(result).containsExactly(firstDto, secondDto);
    }

    @Test
    void getVisibleReturnsChannelAsDtoWhenGuardAllows() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        channel.setVisibility(ChannelVisibilityEnum.PUBLIC);
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(channelMapper.toDto(channel)).thenReturn(expectedDto);

        ChannelDto result = service.getVisible(workspaceId, channelId, userId);

        assertThat(result).isEqualTo(expectedDto);
        verify(conversationAccessGuard).ensureVisible(channel, userId);
    }

    @Test
    void getVisiblePropagatesForbiddenFromGuard() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        channel.setVisibility(ChannelVisibilityEnum.PRIVATE);

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        doThrow(new ForbiddenException("error.channel.notMember"))
                .when(conversationAccessGuard).ensureVisible(channel, userId);

        assertThatThrownBy(() -> service.getVisible(workspaceId, channelId, userId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.channel.notMember");
    }

    @Test
    void getAllVisibleReturnsPublicAndMemberPrivateChannelsAsDtos() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        ConversationEntity publicChannel = channelWithMember(workspaceId, UUID.randomUUID(), UUID.randomUUID());
        publicChannel.setVisibility(ChannelVisibilityEnum.PUBLIC);
        ConversationEntity privateChannelForUser = channelWithMember(workspaceId, UUID.randomUUID(), userId);
        privateChannelForUser.setVisibility(ChannelVisibilityEnum.PRIVATE);
        ConversationEntity hiddenPrivateChannel = channelWithMember(workspaceId, UUID.randomUUID(), UUID.randomUUID());
        hiddenPrivateChannel.setVisibility(ChannelVisibilityEnum.PRIVATE);

        ChannelDto publicDto = new ChannelDto(publicChannel.getId(), workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of());
        ChannelDto privateDto = new ChannelDto(privateChannelForUser.getId(), workspaceId, "Engineering", "Team coordination",
                ChannelVisibilityEnum.PRIVATE, userId, null, null, Set.of(userId));

        when(conversationRepository.findAllByWorkspaceIdAndTypeAndDeletedFalse(workspaceId, ConversationTypeEnum.CHANNEL))
                .thenReturn(List.of(publicChannel, privateChannelForUser, hiddenPrivateChannel));
        when(conversationAccessGuard.isMember(privateChannelForUser, userId)).thenReturn(true);
        when(conversationAccessGuard.isMember(hiddenPrivateChannel, userId)).thenReturn(false);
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
        ConversationEntity channel = channelWithMember(workspaceId, channelId, userId);
        ChannelDto inputDto = new ChannelDto(
                channelId, workspaceId, "Product", "Product planning",
                ChannelVisibilityEnum.PRIVATE, userId, null, null, Set.of(userId)
        );
        ChannelDto expectedDto = new ChannelDto(channelId, workspaceId, "Product", "Product planning",
                ChannelVisibilityEnum.PRIVATE, userId, null, null, Set.of(userId));

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(conversationRepository.existsByWorkspaceIdAndTypeAndNameAndDeletedFalseAndIdNot(workspaceId, ConversationTypeEnum.CHANNEL, "Product", channelId))
                .thenReturn(false);
        when(conversationRepository.save(channel)).thenReturn(channel);
        when(channelMapper.toDto(channel)).thenReturn(expectedDto);

        ChannelDto result = service.update(workspaceId, channelId, inputDto);

        assertThat(result).isSameAs(expectedDto);
        assertThat(channel.getName()).isEqualTo("Product");
        assertThat(channel.getDescription()).isEqualTo("Product planning");
        assertThat(channel.getVisibility()).isEqualTo(ChannelVisibilityEnum.PRIVATE);
        verify(conversationRepository).save(channel);
    }

    @Test
    void updateThrowsWhenNewChannelNameAlreadyExistsInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ChannelDto inputDto = new ChannelDto(
                channelId, workspaceId, "Product", "Product planning",
                ChannelVisibilityEnum.PUBLIC, UUID.randomUUID(), null, null, Set.of()
        );

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channelWithMember(workspaceId, channelId, UUID.randomUUID())));
        when(conversationRepository.existsByWorkspaceIdAndTypeAndNameAndDeletedFalseAndIdNot(workspaceId, ConversationTypeEnum.CHANNEL, "Product", channelId))
                .thenReturn(true);

        assertThatThrownBy(() -> service.update(workspaceId, channelId, inputDto))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("error.channel.nameExists");

        verify(conversationRepository, never()).save(any(ConversationEntity.class));
    }

    @Test
    void deleteSoftDeletesChannelAndMessages() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ConversationEntity channel = channelWithMember(workspaceId, channelId, UUID.randomUUID());
        MessageEntity firstMessage = messageInChannel(channel, UUID.randomUUID());
        MessageEntity secondMessage = messageInChannel(channel, UUID.randomUUID());
        channel.getMessages().add(firstMessage);
        channel.getMessages().add(secondMessage);

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.of(channel));
        when(conversationRepository.save(channel)).thenReturn(channel);

        service.delete(workspaceId, channelId);

        assertThat(channel.isDeleted()).isTrue();
        assertThat(firstMessage.getContentDeleted()).isTrue();
        assertThat(firstMessage.isDeleted()).isTrue();
        assertThat(secondMessage.getContentDeleted()).isTrue();
        assertThat(secondMessage.isDeleted()).isTrue();
        verify(conversationRepository).save(channel);
    }

    @Test
    void deleteThrowsWhenChannelDoesNotExistInWorkspace() {
        UUID workspaceId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        when(conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.delete(workspaceId, channelId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.channel.notFound");

        verify(conversationRepository, never()).save(any(ConversationEntity.class));
    }

    @Test
    void ensureWorkspaceMemberSucceedsWhenUserIsMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        when(workspaceServiceClient.getWorkspaceMemberRole(workspaceId, userId)).thenReturn(WorkspaceRoleEnum.MEMBER.name());

        service.ensureWorkspaceMember(workspaceId, userId);
        verify(workspaceServiceClient).getWorkspaceMemberRole(workspaceId, userId);
    }

    @Test
    void ensureWorkspaceMemberThrowsDownstreamErrorForNonMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        var downstreamError = new DownstreamServiceException("workspace-service", 403, "Forbidden", "/path");
        when(workspaceServiceClient.getWorkspaceMemberRole(workspaceId, userId)).thenThrow(downstreamError);

        assertThatThrownBy(() -> service.ensureWorkspaceMember(workspaceId, userId))
                .isInstanceOf(DownstreamServiceException.class)
                .hasMessageContaining("Forbidden");
    }

    private ConversationEntity channelWithMember(UUID workspaceId, UUID channelId, UUID userId) {
        ConversationEntity channel = new ConversationEntity();
        channel.setId(channelId);
        channel.setWorkspaceId(workspaceId);
        channel.setType(ConversationTypeEnum.CHANNEL);
        channel.setName("Engineering");
        channel.setDescription("Team coordination");
        channel.setVisibility(ChannelVisibilityEnum.PUBLIC);
        channel.setCreatedBy(userId);

        ConversationMemberEntity member = new ConversationMemberEntity();
        member.setConversation(channel);
        member.setUserId(userId);
        channel.getMembers().add(member);

        return channel;
    }

    private MessageEntity messageInChannel(ConversationEntity channel, UUID userId) {
        MessageEntity message = new MessageEntity();
        message.setConversation(channel);
        message.setUserId(userId);
        message.setContent("Hello");
        return message;
    }
}
