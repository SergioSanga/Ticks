package com.ticks.message.dto.request;

import com.ticks.message.entity.Channel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChannelCreateRequestDto(

        @NotBlank
        @Size(max = 100)
        String name,

        String description,

        @NotNull
        Channel.ChannelType visibility

) {
}