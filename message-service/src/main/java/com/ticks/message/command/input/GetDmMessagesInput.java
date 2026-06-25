package com.ticks.message.command.input;

import java.util.UUID;

public record GetDmMessagesInput(
	UUID workspaceId,
	UUID dmId,
	UUID requestId
) {

}
