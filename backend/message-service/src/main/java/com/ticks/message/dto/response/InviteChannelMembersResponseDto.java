package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record InviteChannelMembersResponseDto(
        @Schema(description = "Updated channel information")
        ChannelResponseDto channel,
        @Schema(description = "User identifiers that were already channel members and were skipped")
        List<UUID> alreadyMemberIds,
        @Schema(description = "Current member user identifiers")
        Set<UUID> memberUserIds
) {
}
