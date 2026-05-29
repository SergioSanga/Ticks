package com.ticks.message.service;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.entity.Channel;

import java.util.UUID;

public interface ChannelService {

    Channel get(UUID workspaceId, UUID channelId);

    Channel create(Channel channel);

    Channel update(UUID workspaceId,
                   UUID channelId,
                   Channel channel);

    void delete(Channel channel);
}
