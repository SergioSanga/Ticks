package com.ticks.message.service;

import com.ticks.message.entity.Channel;

import java.util.List;
import java.util.UUID;

public interface ChannelService {

    Channel get(UUID workspaceId, UUID channelId);

    List<Channel> getAll(UUID workspaceId);

    Channel getVisible(UUID workspaceId, UUID channelId, UUID userId);

    List<Channel> getAllVisible(UUID workspaceId, UUID userId);

    Channel create(Channel channel);

    Channel update(UUID workspaceId,
                   UUID channelId,
                   Channel channel);

    void delete(UUID workspaceId,
                UUID channelId);
}
