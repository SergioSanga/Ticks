package com.ticks.message.dto.request;

import com.ticks.message.entity.Channel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChannelCreateRequestDto(

        @NotBlank(message = "Channel name is required")
        @Size(max = 100, message = "Channel name must be 100 characters or fewer")
        String name,

        String description,

        @NotNull(message = "Channel visibility is required and must be PUBLIC or PRIVATE")
        Channel.ChannelType visibility

) {
}
