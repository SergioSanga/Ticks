package com.ticks.message.service;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;
import com.ticks.message.entity.ChannelMember;
import com.ticks.message.exception.DuplicateChannelNameException;
import com.ticks.message.mapper.ChannelMapper;
import com.ticks.message.repository.AuditManager;
import com.ticks.message.repository.ChannelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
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
    @Transactional
    public ChannelResponseDto create(UUID workspaceId, UUID creatorId, ChannelCreateRequestDto request) {
        String channelName = request.name().trim();
        if (channelRepository.existsByWorkspaceIdAndNameIgnoreCase(workspaceId, channelName)) {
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

        return channelMapper.toResponse(channelRepository.save(channel));
    }
}
