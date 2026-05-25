package com.ticks.message.service;

import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.response.ChannelResponseDto;

import java.util.UUID;

public interface ChannelService {

    ChannelResponseDto create(UUID workspaceId, UUID creatorId, ChannelCreateRequestDto request);

    ChannelResponseDto update(UUID workspaceId,
                              UUID channelId,
                              UUID userId,
                              String workspaceRole,
                              ChannelUpdateRequestDto request);
}
