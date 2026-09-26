package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "Read progress of the other members of a conversation")
public record ConversationReadStateResponseDto(
    @Schema(description = "Conversation identifier")
    UUID conversationId,
    @Schema(description = "Read state of every member except the requester")
    List<MemberReadStateDto> members
) {}
