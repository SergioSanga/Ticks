package com.ticks.message.dto.request;

import com.ticks.message.constants.ChannelVisibilityEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record ChannelVisibilityRequestDto(

        @Schema(description = "Channel visibility", example = "PRIVATE")
        @NotNull(message = "{validation.channel.visibility.required}")
        ChannelVisibilityEnum visibility

) {
}
