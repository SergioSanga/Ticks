package com.ticks.message.service;

import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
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

import java.util.List;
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
    public Channel get(UUID workspaceId, UUID channelId) {
        return channelRepository.findByIdAndWorkspaceIdAndIsRemovedFalse(channelId, workspaceId)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Channel> getAll(UUID workspaceId) {
        return channelRepository.findAllByWorkspaceIdAndIsRemovedFalse(workspaceId);
    }

    @Override
    @Transactional(readOnly = true)
    public Channel getVisible(UUID workspaceId, UUID channelId, UUID userId) {
        Channel channel = channelRepository.findByIdAndWorkspaceIdAndIsRemovedFalse(channelId, workspaceId)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found"));

        if (channel.getType() == Channel.ChannelType.PUBLIC || isMember(channel, userId)) {
            return channel;
        }

        throw new ChannelNotFoundException("Channel not found");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Channel> getAllVisible(UUID workspaceId, UUID userId) {
        return channelRepository.findAllByWorkspaceIdAndIsRemovedFalse(workspaceId)
                .stream()
                .filter(channel -> channel.getType() == Channel.ChannelType.PUBLIC || isMember(channel, userId))
                .toList();
    }

    @Override
    @Transactional
    public Channel create(Channel channel) {
        String channelName = channel.getName().trim();
        UUID workspaceId = channel.getWorkspaceId();

        if (channelRepository.existsByWorkspaceIdAndName(workspaceId, channelName)) {
            log.warn("Channel creation rejected because name '{}' already exists in workspace {}", channelName, workspaceId);
            throw new DuplicateChannelNameException("Channel name already exists in this workspace");
        }

        auditManager.audit(channel);

        return channelRepository.save(channel);
    }

    @Override
    @Transactional
    public Channel update(UUID workspaceId,
                          UUID channelId,
                          Channel channel) {

        String channelName = channel.getName().trim();
        if (channelRepository.existsByWorkspaceIdAndNameAndIdNot(workspaceId, channelName, channelId)) {
            log.warn("Channel update rejected because name '{}' already exists in workspace {}", channelName, workspaceId);
            throw new DuplicateChannelNameException("Channel name already exists in this workspace");
        }

        auditManager.audit(channel);

        return channelRepository.save(channel);
    }

    @Override
    @Transactional
    public void delete(UUID workspaceId,
                       UUID channelId) {

        Channel channel = channelRepository.findByIdAndWorkspaceIdAndIsRemovedFalse(channelId, workspaceId)
                .orElseThrow(() -> new ChannelNotFoundException("Channel not found"));

        channel.setIsRemoved(true);
        auditManager.audit(channel);

        for (Message message : channel.getMessages()) {
            message.setIsDeleted(true);
            message.setIsRemoved(true);
            auditManager.audit(message);
        }

        channelRepository.save(channel);
    }

    private boolean isMember(Channel channel, UUID userId) {
        return channel.getMembers()
                .stream()
                .anyMatch(member -> userId.equals(member.getUserId()));
    }
}
