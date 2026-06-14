package com.ticks.message.service;

import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.constants.ChannelRoleEnum;

import java.util.List;
import java.util.UUID;

public interface ChannelService {

    ChannelDto get(UUID workspaceId, UUID channelId);

    List<ChannelDto> getAll(UUID workspaceId);

    ChannelDto getVisible(UUID workspaceId, UUID channelId, UUID userId);

    List<ChannelDto> getAllVisible(UUID workspaceId, UUID userId);

    ChannelDto create(ChannelDto dto);

    ChannelDto update(UUID workspaceId, UUID channelId, ChannelDto dto);

    void delete(UUID workspaceId, UUID channelId);

    ChannelDto getChannelWithMembersData(UUID workspaceId, UUID channelId);

    List<ChannelMemberResponseDto> getChannelMembers(UUID workspaceId, UUID channelId, UUID userId);

    ChannelResponseDto addChannelMember(UUID workspaceId, UUID channelId, UUID userId);

    void removeChannelMember(UUID workspaceId, UUID channelId, UUID userId);

    void setFavorite(UUID workspaceId, UUID channelId, UUID userId, boolean favorite);

    ChannelRoleEnum getMemberChannelRole(UUID workspaceId, UUID channelId, UUID userId);

    ChannelMemberResponseDto updateMemberRole(UUID workspaceId, UUID channelId, UUID targetUserId, ChannelRoleEnum newRole);

    long countChannelOwners(UUID workspaceId, UUID channelId);

    boolean canEditWorkspace(String workspaceRole);
}
