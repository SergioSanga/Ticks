package com.ticks.message.command.input;

import com.ticks.message.dto.request.InviteUsersToChannelRequestDto;

import java.util.UUID;

public record InviteChannelMembersInput(
        UUID workspaceId,
        UUID channelId,
        UUID userId,
        String workspaceRole,
        InviteUsersToChannelRequestDto request
) {
}
