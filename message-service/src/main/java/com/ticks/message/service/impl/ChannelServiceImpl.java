package com.ticks.message.service.impl;

import com.ticks.message.constants.ChannelTypeEnum;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.gateway.workspaceservice.WorkspaceServiceClient;
import com.ticks.message.model.entity.ChannelEntity;
import com.ticks.message.model.entity.ChannelMemberEntity;
import com.ticks.message.model.entity.MessageEntity;
import com.ticks.message.constants.ChannelRoleEnum;
import com.ticks.message.constants.WorkspaceRoleEnum;
import com.ticks.message.exception.ConflictException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.model.repository.AuditManager;
import com.ticks.message.model.repository.ChannelRepository;
import com.ticks.message.service.ChannelService;
import com.ticks.message.util.function.MessageManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;


@Service
@Slf4j
public class ChannelServiceImpl implements ChannelService {

    private final ChannelRepository channelRepository;

    private final ChannelMapper channelMapper;

    private final AuditManager auditManager;

    private final MessageManager messageManager;

    private final WorkspaceServiceClient workspaceServiceClient;

    public ChannelServiceImpl(ChannelRepository channelRepository,
                              ChannelMapper channelMapper,
                              AuditManager auditManager,
                              MessageManager messageManager,
                              WorkspaceServiceClient workspaceServiceClient) {

        this.channelRepository = channelRepository;
        this.channelMapper = channelMapper;
        this.auditManager = auditManager;
        this.messageManager = messageManager;
        this.workspaceServiceClient = workspaceServiceClient;
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto get(UUID workspaceId, UUID channelId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));
        return channelMapper.toDto(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> getAll(UUID workspaceId) {
        List<ChannelEntity> channels = channelRepository.findAllByWorkspaceIdAndDeletedFalse(workspaceId);
        return channelMapper.toDto(channels);
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto getVisible(UUID workspaceId, UUID channelId, UUID userId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        if (channel.getType() == ChannelTypeEnum.PUBLIC || isMember(channel, userId)) {
            return withFavorite(channelMapper.toDto(channel), channel, userId);
        }

        throw new NotFoundException(messageManager.getMessage("error.channel.notFound"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelDto> getAllVisible(UUID workspaceId, UUID userId) {
        return channelRepository.findAllByWorkspaceIdAndDeletedFalse(workspaceId)
                .stream()
                .filter(channel -> channel.getType() == ChannelTypeEnum.PUBLIC || isMember(channel, userId))
                .map(channel -> withFavorite(channelMapper.toDto(channel), channel, userId))
                .sorted(Comparator.comparing(ChannelDto::favorite).reversed())
                .toList();
    }

    @Override
    @Transactional
    public ChannelDto create(ChannelDto dto) {
        String channelName = dto.name().trim();

        if (channelRepository.existsByWorkspaceIdAndName(dto.workspaceId(), channelName)) {
            log.warn("Channel creation rejected because name '{}' already exists in workspace {}", channelName, dto.workspaceId());
            throw new ConflictException(messageManager.getMessage("error.channel.nameExists"));
        }

        ChannelEntity channel = channelMapper.toEntity(dto);
        channel.setName(channelName);
        channel.setWorkspaceId(dto.workspaceId());
        channel.setCreatedBy(dto.createdBy());

        if (dto.memberUserIds() != null && !dto.memberUserIds().isEmpty()) {
            for (UUID userId : dto.memberUserIds()) {
                ChannelMemberEntity member =                 new ChannelMemberEntity();
                member.setChannel(channel);
                member.setUserId(userId);
                member.setRole(userId.equals(dto.createdBy()) ? ChannelRoleEnum.OWNER : ChannelRoleEnum.MEMBER);
                channel.getMembers().add(member);
            }
        }

        auditManager.audit(channel);
        ChannelEntity saved = channelRepository.save(channel);

        return channelMapper.toDto(saved);
    }

    @Override
    @Transactional
    public ChannelDto update(UUID workspaceId, UUID channelId, ChannelDto dto) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        String channelName = dto.name().trim();
        if (channelRepository.existsByWorkspaceIdAndNameAndIdNot(workspaceId, channelName, channelId)) {
            log.warn("Channel update rejected because name '{}' already exists in workspace {}", channelName, workspaceId);
            throw new ConflictException(messageManager.getMessage("error.channel.nameExists"));
        }

        channel.setName(channelName);
        channel.setDescription(dto.description());
        channel.setType(dto.type());

        auditManager.audit(channel);
        ChannelEntity saved = channelRepository.save(channel);

        return channelMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelDto getChannelWithMembersData(UUID workspaceId, UUID channelId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));
        return channelMapper.toDto(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChannelMemberResponseDto> getChannelMembers(UUID workspaceId, UUID channelId, UUID userId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        if (channel.getType() == ChannelTypeEnum.PRIVATE && !isMember(channel, userId)) {
            throw new NotFoundException(messageManager.getMessage("error.channel.notFound"));
        }

        return channel.getMembers().stream()
                .map(channelMapper::toMemberResponse)
                .toList();
    }

    @Override
    @Transactional
    public ChannelResponseDto addChannelMember(UUID workspaceId, UUID channelId, UUID userId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        ChannelMemberEntity member =                 new ChannelMemberEntity();
        member.setChannel(channel);
        member.setUserId(userId);
        channel.getMembers().add(member);

        auditManager.audit(channel);
        channelRepository.save(channel);

        return channelMapper.toResponse(channel);
    }

    @Override
    @Transactional
    public void removeChannelMember(UUID workspaceId, UUID channelId, UUID userId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        ChannelMemberEntity member = channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notMember")));

        channel.getMembers().remove(member);
        auditManager.audit(channel);
        channelRepository.save(channel);
    }

    @Override
    @Transactional
    public void delete(UUID workspaceId,
                       UUID channelId) {

        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        channel.setDeleted(true);
        channel.setDeletedAt(LocalDateTime.now());
        auditManager.audit(channel);

        for (MessageEntity message : channel.getMessages()) {
            message.setContentDeleted(true);
            message.setDeleted(true);
            message.setDeletedAt(LocalDateTime.now());
            auditManager.audit(message);
        }

        channelRepository.save(channel);
    }

    @Override
    @Transactional(readOnly = true)
    public long countChannelOwners(UUID workspaceId, UUID channelId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        return channel.getMembers().stream()
                .filter(m -> ChannelRoleEnum.OWNER == m.getRole())
                .count();
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelRoleEnum getMemberChannelRole(UUID workspaceId, UUID channelId, UUID userId) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        return channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .map(ChannelMemberEntity::getRole)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notMember")));
    }

    @Override
    @Transactional
    public ChannelMemberResponseDto updateMemberRole(UUID workspaceId, UUID channelId, UUID targetUserId, ChannelRoleEnum newRole) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        ChannelMemberEntity member = channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(targetUserId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notMember")));

        member.setRole(newRole);
        auditManager.audit(channel);
        channelRepository.save(channel);

        return channelMapper.toMemberResponse(member);
    }

    @Override
    @Transactional
    public void setFavorite(UUID workspaceId, UUID channelId, UUID userId, boolean favorite) {
        ChannelEntity channel = channelRepository.findByIdAndWorkspaceIdAndDeletedFalse(channelId, workspaceId)
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notFound")));

        ChannelMemberEntity member = channel.getMembers().stream()
                .filter(m -> m.getUserId().equals(userId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException(messageManager.getMessage("error.channel.notMember")));

        member.setFavorite(favorite);
        channelRepository.save(channel);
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

    private boolean isMember(ChannelEntity channel, UUID userId) {
        return channel.getMembers()
                .stream()
                .anyMatch(member -> userId.equals(member.getUserId()));
    }

    private ChannelDto withFavorite(ChannelDto dto, ChannelEntity channel, UUID userId) {
        boolean isFav = channel.getMembers().stream()
                .anyMatch(m -> userId.equals(m.getUserId()) && Boolean.TRUE.equals(m.getFavorite()));
        return new ChannelDto(
                dto.id(), dto.workspaceId(), dto.name(), dto.description(),
                dto.type(), dto.createdBy(), dto.createdAt(), dto.updatedAt(),
                dto.memberUserIds(), isFav
        );
    }
}
