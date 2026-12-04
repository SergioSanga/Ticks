package com.ticks.message.dto.request;

import com.ticks.message.constants.ChannelVisibilityEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record ChannelUpdateRequestDto(

        @Schema(description = "Channel name", example = "engineering")
        @NotBlank(message = "{validation.channel.name.required}")
        @Size(min = 3, max = 100, message = "{validation.channel.name.size}")
        String name,

        @Schema(description = "Optional channel description", example = "Team coordination and planning")
        @Size(max = 500, message = "{validation.channel.description.size}")
        String description,

        @Schema(description = "Channel visibility", example = "PRIVATE")
        @NotNull(message = "{validation.channel.visibility.required}")
        ChannelVisibilityEnum visibility

) {
}
