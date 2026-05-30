package com.ticks.message.dto.request;

import com.ticks.message.entity.Channel;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChannelVisibilityRequestDto(

        @Schema(description = "Channel visibility", example = "PRIVATE")
        @NotNull(message = "Channel visibility is required and must be PUBLIC or PRIVATE")
        Channel.ChannelType visibility

) {
}
