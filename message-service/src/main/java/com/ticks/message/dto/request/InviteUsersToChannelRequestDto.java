package com.ticks.message.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record InviteUsersToChannelRequestDto(
        @Schema(description = "List of user identifiers to invite to the channel")
        @NotNull(message = "{validation.channel.memberIds.required}")
        List<@NotNull UUID> memberIds
) {
}
