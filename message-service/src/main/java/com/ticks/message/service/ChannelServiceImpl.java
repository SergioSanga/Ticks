package com.ticks.message.service;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
import com.ticks.message.entity.Message;
import com.ticks.message.enums.WorkspaceRole;
import com.ticks.message.exception.ChannelNotFoundException;
import com.ticks.message.exception.DuplicateChannelNameException;
import com.ticks.message.exception.ForbiddenChannelOperationException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.repository.AuditManager;
import com.ticks.message.repository.ChannelRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;


@Service
@Slf4j
public class ChannelServiceImpl implements ChannelService {

    private final ChannelRepository channelRepository;

    private final ChannelMapper channelMapper;

    private final AuditManager auditManager;

    public ChannelServiceImpl(ChannelRepository channelRepository,
                              ChannelMapper channelMapper,
                              AuditManager auditManager) {

        this.channelRepository = channelRepository;
        this.channelMapper = channelMapper;
        this.auditManager = auditManager;
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelResponseDto get(UUID workspaceId, UUID channelId) {
        Channel channel = channelRepository.findByIdAndWorkspaceIdAndIsRemovedFalse(channelId, workspaceId)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found"));

        return channelMapper.toResponse(channel);
    }

    @Override
    @Transactional
    public ChannelResponseDto create(UUID workspaceId, UUID creatorId, ChannelCreateRequestDto request) {
        String channelName = request.name().trim();
        log.info("Creating channel '{}' for workspace {}", channelName, workspaceId);
        if (channelRepository.existsByWorkspaceIdAndName(workspaceId, channelName)) {
            log.warn("Channel creation rejected because name '{}' already exists in workspace {}", channelName, workspaceId);
            throw new DuplicateChannelNameException("Channel name already exists in this workspace");
        }

        Channel channel = new Channel();
        channel.setWorkspaceId(workspaceId);
        channel.setName(channelName);
        channel.setDescription(request.description());
        channel.setType(request.visibility());
        channel.setCreatedBy(creatorId);

        ChannelMember creatorMember = new ChannelMember();
        creatorMember.setChannel(channel);
        creatorMember.setUserId(creatorId);
        channel.getMembers().add(creatorMember);

        auditManager.audit(channel);

        ChannelResponseDto response = channelMapper.toResponse(channelRepository.save(channel));
        log.info("Channel '{}' created with id {} in workspace {}", response.name(), response.id(), workspaceId);
        return response;
    }

    @Override
    @Transactional
    public ChannelResponseDto update(UUID workspaceId,
                                     UUID channelId,
                                     UUID userId,
                                     String workspaceRole,
                                     ChannelUpdateRequestDto request) {
        Channel channel = channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found"));

        if (!canEdit(workspaceRole)) {
            log.warn("User {} attempted to update channel {} in workspace {} without sufficient role", userId, channelId, workspaceId);
            throw new ForbiddenChannelOperationException("User does not have permission to edit this channel");
        }

        String channelName = request.name().trim();
        if (channelRepository.existsByWorkspaceIdAndNameIgnoreCaseAndIdNot(workspaceId, channelName, channelId)) {
            log.warn("Channel update rejected because name '{}' already exists in workspace {}", channelName, workspaceId);
            throw new DuplicateChannelNameException("Channel name already exists in this workspace");
        }

        channel.setName(channelName);
        channel.setDescription(request.description());
        channel.setType(request.visibility());
        auditManager.audit(channel);

        ChannelResponseDto response = channelMapper.toResponse(channelRepository.save(channel));
        log.info("Channel {} updated in workspace {}", channelId, workspaceId);
        return response;
    }

    @Override
    @Transactional
    public void delete(UUID workspaceId, UUID channelId, UUID userId, String workspaceRole) {
        Channel channel = channelRepository.findByIdAndWorkspaceId(channelId, workspaceId)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found"));

        if (!canEdit(workspaceRole)) {
            log.warn("User {} attempted to delete channel {} in workspace {} without sufficient role", userId, channelId, workspaceId);
            throw new ForbiddenChannelOperationException("User does not have permission to delete this channel");
        }

        channel.setIsRemoved(true);
        auditManager.audit(channel);

        for (Message message : channel.getMessages()) {
            message.setIsDeleted(true);
            message.setIsRemoved(true);
            auditManager.audit(message);
        }

        channelRepository.save(channel);
        log.info("Channel {} soft-deleted in workspace {}", channelId, workspaceId);
    }

    private boolean canEdit(String workspaceRole) {
        if (workspaceRole == null || workspaceRole.isBlank()) {
            return false;
        }

        WorkspaceRole role = WorkspaceRole.valueOf(
                workspaceRole.trim().toUpperCase()
        );

        return role == WorkspaceRole.ADMIN
                || role == WorkspaceRole.WORKSPACE_ADMIN
                || role == WorkspaceRole.OWNER;
    }
}
