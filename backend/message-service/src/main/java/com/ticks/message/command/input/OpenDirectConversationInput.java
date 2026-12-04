package com.ticks.message.command.input;

import java.util.UUID;

public record OpenDirectConversationInput(
	UUID workspaceId,
	UUID requesterId,
	UUID targetUserId
) {

}
