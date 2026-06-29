package com.ticks.message.dto.request;

import com.ticks.message.constants.MessageTypeEnum;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDmMessageRequestDto(
	@NotBlank
	@Size(max = 4000)
	String content,

	MessageTypeEnum
	messageType
) {

}
