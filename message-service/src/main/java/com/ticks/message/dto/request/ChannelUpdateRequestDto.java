package com.ticks.message.dto.request;

import com.ticks.message.entity.Channel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChannelUpdateRequestDto(

        @NotBlank(message = "Channel name is required")
        @Size(min = 3, max = 100, message = "Channel name must be between 3 and 100 characters")
        String name,

        @Size(max = 500, message = "Description must be 500 characters or fewer")
        String description,

        @NotBlank(message = "Channel type is required and must be PUBLIC or PRIVATE")
        Channel.ChannelType visibility

) {
}
