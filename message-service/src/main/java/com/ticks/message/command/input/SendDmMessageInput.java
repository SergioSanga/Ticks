package com.ticks.message.command.input;

import java.util.UUID;

import com.ticks.message.dto.request.CreateDmMessageRequestDto;

public record SendDmMessageInput(
	UUID workspaceId,
	UUID dmId,
	UUID senderId,
	CreateDmMessageRequestDto request
) {

}
