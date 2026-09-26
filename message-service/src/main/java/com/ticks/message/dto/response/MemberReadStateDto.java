package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Last moment a conversation member read the conversation")
public record MemberReadStateDto(
    @Schema(description = "Member user identifier")
    UUID userId,
    @Schema(description = "Last read timestamp, null if the member never opened the conversation")
    LocalDateTime lastReadAt
) {}
