package com.ticks.message.dto.request;

import com.ticks.message.constants.ChannelTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record ChannelUpdateRequestDto(

        @Schema(description = "Channel name", example = "engineering")
        @NotBlank(message = "Channel name is required")
        @Size(min = 3, max = 100, message = "Channel name must be between 3 and 100 characters")
        String name,

        @Schema(description = "Optional channel description", example = "Team coordination and planning")
        @Size(max = 500, message = "Description must be 500 characters or fewer")
        String description,

        @Schema(description = "Channel visibility", example = "PRIVATE")
        @NotNull(message = "Channel type is required and must be PUBLIC or PRIVATE")
        ChannelTypeEnum visibility

) {
}
