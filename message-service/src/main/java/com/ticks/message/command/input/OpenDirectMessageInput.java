package com.ticks.message.command.input;

import java.util.UUID;

public record OpenDirectMessageInput(
	UUID workspaceId,
	UUID requesterId,
	UUID targetUserId
) {

}
