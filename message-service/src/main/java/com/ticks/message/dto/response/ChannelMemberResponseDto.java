package com.ticks.message.dto.response;

import com.ticks.message.constants.ConversationRoleEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

public record ChannelMemberResponseDto(
        @Schema(description = "User identifier")
        UUID userId,
        @Schema(description = "Channel role")
        ConversationRoleEnum role,
        @Schema(description = "When the user joined the channel")
        LocalDateTime joinedAt
) {
}
