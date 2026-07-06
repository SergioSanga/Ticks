package com.ticks.message.dto.request;

import com.ticks.message.constants.ChannelVisibilityEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

public record ChannelPatchRequestDto(

        @Schema(description = "Channel name", example = "engineering")
        @Size(min = 3, max = 100, message = "{validation.channel.name.size}")
        String name,

        @Schema(description = "Optional channel description", example = "Team coordination and planning")
        @Size(max = 500, message = "{validation.channel.description.size}")
        String description,

        @Schema(description = "Channel visibility", example = "PRIVATE")
        ChannelVisibilityEnum visibility

) {
}
