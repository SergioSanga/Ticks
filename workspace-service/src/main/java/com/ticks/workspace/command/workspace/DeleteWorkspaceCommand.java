package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class DeleteWorkspaceCommand extends AbstractCommand {

    private final WorkspaceService workspaceService;

    private UUID id;
    private UUID userId;

    public DeleteWorkspaceCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    public void setInput(UUID id, UUID userId) {
        this.id = id;
        this.userId = userId;
    }

    @Override
    protected void onExecute() {
        workspaceService.delete(id, userId);
    }
}