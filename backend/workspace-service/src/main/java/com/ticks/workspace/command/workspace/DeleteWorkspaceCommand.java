package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.DeleteWorkspaceInput;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class DeleteWorkspaceCommand extends AbstractCommand<DeleteWorkspaceInput, Void> {

    private final WorkspaceService workspaceService;

    public DeleteWorkspaceCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected Void onExecute(DeleteWorkspaceInput input) {
        workspaceService.delete(input.id(), input.userId());
        return null;
    }
}
