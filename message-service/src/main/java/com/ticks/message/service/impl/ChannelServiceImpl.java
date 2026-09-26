package com.ticks.message.service.impl;

import com.ticks.message.constants.ChannelVisibilityEnum;
import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.entity.ConversationEntity;
import com.ticks.message.entity.ConversationMemberEntity;
import com.ticks.message.entity.MessageEntity;
import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.constants.WorkspaceRoleEnum;
import com.ticks.message.exception.ConflictException;
import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.repository.ConversationRepository;
import com.ticks.message.service.ChannelService;
import com.ticks.message.service.ConversationAccessGuard;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;


@Service
@Slf4j
public class ChannelServiceImpl implements ChannelService {

    private final ConversationRepository conversationRepository;

    private final ChannelMapper channelMapper;

    private final WorkspaceServiceClient workspaceServiceClient;

    private final ConversationAccessGuard conversationAccessGuard;

    public ChannelServiceImpl(ConversationRepository conversationRepository,
                              ChannelMapper channelMapper,
                              WorkspaceServiceClient workspaceServiceClient,
                              ConversationAccessGuard conversationAccessGuard) {

        this.conversationRepository = conversationRepository;
        this.channelMapper = channelMapper;
        this.workspaceServiceClient = workspaceServiceClient;
        this.conversationAccessGuard = conversationAccessGuard;
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto get(UUID workspaceId, UUID channelId) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));
        return channelMapper.toDto(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> getAll(UUID workspaceId) {
        List<ConversationEntity> channels = conversationRepository.findAllByWorkspaceIdAndTypeAndDeletedFalse(workspaceId, ConversationTypeEnum.CHANNEL);
        return channelMapper.toDto(channels);
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto getVisible(UUID workspaceId, UUID channelId, UUID userId) {
        ensureWorkspaceMember(workspaceId, userId);
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        conversationAccessGuard.ensureVisible(channel, userId);
        return withFavorite(channelMapper.toDto(channel), channel, userId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> getAllVisible(UUID workspaceId, UUID userId) {
        ensureWorkspaceMember(workspaceId, userId);
        return conversationRepository.findAllByWorkspaceIdAndTypeAndDeletedFalse(workspaceId, ConversationTypeEnum.CHANNEL)
                .stream()
                .filter(channel -> channel.getVisibility() == ChannelVisibilityEnum.PUBLIC
                        || conversationAccessGuard.isMember(channel, userId))
                .map(channel -> withFavorite(channelMapper.toDto(channel), channel, userId))
                .sorted(Comparator.comparing(ChannelDto::favorite).reversed())
                .toList();
    }

    @Override
    @Transactional
    public ChannelDto create(ChannelDto dto) {
        ensureWorkspaceMember(dto.workspaceId(), dto.createdBy());
        String channelName = dto.name().trim();

        if (conversationRepository.existsByWorkspaceIdAndTypeAndNameAndDeletedFalse(dto.workspaceId(), ConversationTypeEnum.CHANNEL, channelName)) {
            log.warn("Channel creation rejected because name '{}' already exists in workspace {}", channelName, dto.workspaceId());
            throw new ConflictException("error.channel.nameExists");
        }

        ConversationEntity channel = channelMapper.toEntity(dto);
        channel.setType(ConversationTypeEnum.CHANNEL);
        channel.setName(channelName);
        channel.setWorkspaceId(dto.workspaceId());
        channel.setCreatedBy(dto.createdBy());
        if (com.ticks.message.constants.ApiRoutes.DEFAULT_CHANNEL_NAME.equalsIgnoreCase(channelName)) {
            channel.setDirectKey(com.ticks.message.constants.ApiRoutes.DEFAULT_CHANNEL_NAME);
        }

        if (dto.memberUserIds() != null && !dto.memberUserIds().isEmpty()) {
            for (UUID userId : dto.memberUserIds()) {
                ConversationMemberEntity member = new ConversationMemberEntity();
                member.setConversation(channel);
                member.setUserId(userId);
                member.setRole(userId.equals(dto.createdBy()) ? ConversationRoleEnum.OWNER : ConversationRoleEnum.MEMBER);
                channel.getMembers().add(member);
            }
        }

        ConversationEntity saved = conversationRepository.save(channel);

        if (saved.getVisibility() == ChannelVisibilityEnum.PUBLIC) {
            autoJoinMembersToPublicChannel(saved.getWorkspaceId(), saved.getId());
        }

        return channelMapper.toDto(saved);
    }

    @Override
    @Transactional
    public ChannelDto update(UUID workspaceId, UUID channelId, ChannelDto dto) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        String channelName = dto.name().trim();
        if (conversationRepository.existsByWorkspaceIdAndTypeAndNameAndDeletedFalseAndIdNot(workspaceId, ConversationTypeEnum.CHANNEL, channelName, channelId)) {
            log.warn("Channel update rejected because name '{}' already exists in workspace {}", channelName, workspaceId);
            throw new ConflictException("error.channel.nameExists");
        }

        channel.setName(channelName);
        channel.setDescription(dto.description());
        channel.setVisibility(dto.visibility());

        ConversationEntity saved = conversationRepository.save(channel);

        return channelMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto getChannelWithMembersData(UUID workspaceId, UUID channelId) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));
        return channelMapper.toDto(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelMemberResponseDto> getChannelMembers(UUID workspaceId, UUID channelId, UUID userId) {
        ensureWorkspaceMember(workspaceId, userId);
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        conversationAccessGuard.ensureVisible(channel, userId);

        return channel.getMembers().stream()
                .map(channelMapper::toMemberResponse)
                .toList();
    }

    @Override
    @Transactional
    public ChannelResponseDto addChannelMember(UUID workspaceId, UUID channelId, UUID userId) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        ConversationMemberEntity member = new ConversationMemberEntity();
        member.setConversation(channel);
        member.setUserId(userId);
        channel.getMembers().add(member);

        conversationRepository.save(channel);

        return channelMapper.toResponse(channel);
    }

    @Override
    @Transactional
    public void removeChannelMember(UUID workspaceId, UUID channelId, UUID userId) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        ConversationMemberEntity member = channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("error.channel.notMember"));

        channel.getMembers().remove(member);
        conversationRepository.save(channel);
    }

    @Override
    @Transactional
    public void delete(UUID workspaceId,
                       UUID channelId) {

        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        channel.setDeleted(true);
        channel.setDeletedAt(LocalDateTime.now());

        for (MessageEntity message : channel.getMessages()) {
            message.setContentDeleted(true);
            message.setDeleted(true);
            message.setDeletedAt(LocalDateTime.now());
        }

        conversationRepository.save(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public long countChannelOwners(UUID workspaceId, UUID channelId) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        return channel.getMembers().stream()
                .filter(m -> ConversationRoleEnum.OWNER == m.getRole())
                .count();
    }

    @Override
    @Transactional(readOnly = true)
    public ConversationRoleEnum getMemberChannelRole(UUID workspaceId, UUID channelId, UUID userId) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        return channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .map(ConversationMemberEntity::getRole)
                .orElseThrow(() -> new NotFoundException("error.channel.notMember"));
    }

    @Override
    @Transactional
    public ChannelMemberResponseDto updateMemberRole(UUID workspaceId, UUID channelId, UUID targetUserId, ConversationRoleEnum newRole) {
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        ConversationMemberEntity member = channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(targetUserId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("error.channel.notMember"));

        member.setRole(newRole);
        conversationRepository.save(channel);

        return channelMapper.toMemberResponse(member);
    }

    @Override
    @Transactional
    public void setFavorite(UUID workspaceId, UUID channelId, UUID userId, boolean favorite) {
        ensureWorkspaceMember(workspaceId, userId);
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        ConversationMemberEntity member = channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("error.channel.notMember"));

        member.setFavorite(favorite);
        conversationRepository.save(channel);
    }

    @Override
    public boolean canEditWorkspace(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }
        WorkspaceRoleEnum role = WorkspaceRoleEnum.valueOf(workspaceRole.trim().toUpperCase());
        return role == WorkspaceRoleEnum.OWNER || role == WorkspaceRoleEnum.ADMIN;
    }

    @Override
    public String getWorkspaceMemberRole(UUID workspaceId, UUID userId) {
        return workspaceServiceClient.getWorkspaceMemberRole(workspaceId, userId);
    }

    @Override
    public void ensureWorkspaceMember(UUID workspaceId, UUID userId) {
        workspaceServiceClient.getWorkspaceMemberRole(workspaceId, userId);
    }

    @Override
    @Transactional
    public void autoJoinPublicChannels(UUID workspaceId, UUID userId) {
        log.debug("Auto-joining user {} to public channels in workspace {}", userId, workspaceId);
        List<ConversationEntity> publicChannels = conversationRepository
                .findAllByWorkspaceIdAndTypeAndDeletedFalse(workspaceId, ConversationTypeEnum.CHANNEL)
                .stream()
                .filter(c -> c.getVisibility() == ChannelVisibilityEnum.PUBLIC)
                .toList();

        for (ConversationEntity channel : publicChannels) {
            boolean isMember = channel.getMembers().stream()
                    .anyMatch(m -> m.getUserId().equals(userId));
            if (!isMember) {
                ConversationMemberEntity member = new ConversationMemberEntity();
                member.setConversation(channel);
                member.setUserId(userId);
                member.setRole(ConversationRoleEnum.MEMBER);
                channel.getMembers().add(member);
                log.debug("Auto-joined user {} to public channel {}", userId, channel.getId());
            }
        }
        if (!publicChannels.isEmpty()) {
            conversationRepository.saveAll(publicChannels);
        }
    }

    @Override
    @Transactional
    public void autoJoinMembersToPublicChannel(UUID workspaceId, UUID channelId) {
        log.debug("Auto-joining workspace members to new public channel {} in workspace {}", channelId, workspaceId);
        ConversationEntity channel = conversationRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException("error.channel.notFound"));

        if (channel.getVisibility() != ChannelVisibilityEnum.PUBLIC) {
            log.debug("Channel {} is not public, skipping auto-join", channelId);
            return;
        }

        List<UUID> memberIds = workspaceServiceClient.getWorkspaceMemberIds(workspaceId);
        Set<UUID> existingMemberIds = channel.getMembers().stream()
                .map(ConversationMemberEntity::getUserId)
                .collect(Collectors.toSet());

        for (UUID memberId : memberIds) {
            if (!existingMemberIds.contains(memberId)) {
                ConversationMemberEntity member = new ConversationMemberEntity();
                member.setConversation(channel);
                member.setUserId(memberId);
                member.setRole(ConversationRoleEnum.MEMBER);
                channel.getMembers().add(member);
                log.debug("Auto-joined member {} to new public channel {}", memberId, channelId);
            }
        }
        conversationRepository.save(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasGeneralChannel(UUID workspaceId) {
        return conversationRepository.findByWorkspaceIdAndTypeAndDirectKeyAndDeletedFalse(
                        workspaceId, ConversationTypeEnum.CHANNEL, com.ticks.message.constants.ApiRoutes.DEFAULT_CHANNEL_NAME)
                .isPresent();
    }

    private ChannelDto withFavorite(ChannelDto dto, ConversationEntity channel, UUID userId) {
        boolean isFav = channel.getMembers().stream()
                .anyMatch(m -> userId.equals(m.getUserId()) && Boolean.TRUE.equals(m.getFavorite()));
        return new ChannelDto(
                dto.id(), dto.workspaceId(), dto.name(), dto.description(),
                dto.visibility(), dto.createdBy(), dto.createdAt(), dto.updatedAt(),
                dto.memberUserIds(), isFav
        );
    }
}
