package com.ticks.message.dto.request;

import com.ticks.message.constants.ChannelRoleEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateMemberRoleRequestDto(
        @NotNull
        @Schema(description = "New channel role")
        ChannelRoleEnum role
) {
}
