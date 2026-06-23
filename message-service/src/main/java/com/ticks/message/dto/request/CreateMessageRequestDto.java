package com.ticks.message.dto.request;

import java.util.UUID;

import com.ticks.message.constants.MessageTypeEnum;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateMessageRequestDto(
	@NotBlank
	@Size(max = 4000)
	String content,

	MessageTypeEnum messageType,

	UUID parentId
) {

}
