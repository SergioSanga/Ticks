package com.ticks.message.command.input;

import com.ticks.message.dto.request.UpdateMemberRoleRequestDto;

import java.util.UUID;

public record UpdateMemberRoleInput(
        UUID workspaceId,
        UUID channelId,
        UUID userId,
        UUID targetUserId,
        UpdateMemberRoleRequestDto request
) {
}
