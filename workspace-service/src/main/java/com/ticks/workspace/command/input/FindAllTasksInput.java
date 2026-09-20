package com.ticks.workspace.command.input;

import com.ticks.workspace.enums.TaskScope;
import java.util.UUID;

public record FindAllTasksInput(UUID workspaceId, UUID userId, TaskScope scope, UUID channelId) {
    public FindAllTasksInput(UUID workspaceId, UUID userId, TaskScope scope) {
        this(workspaceId, userId, scope, null);
    }
    public FindAllTasksInput(UUID workspaceId, UUID userId) {
        this(workspaceId, userId, TaskScope.ALL);
    }
}
