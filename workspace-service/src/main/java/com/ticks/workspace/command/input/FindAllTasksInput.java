package com.ticks.workspace.command.input;

import com.ticks.workspace.enums.TaskScope;
import java.util.UUID;

public record FindAllTasksInput(UUID workspaceId, UUID userId, TaskScope scope) {
    public FindAllTasksInput(UUID workspaceId, UUID userId) {
        this(workspaceId, userId, TaskScope.ALL);
    }
}
