package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.UpdateWorkspaceInput;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class UpdateWorkspaceCommand extends AbstractCommand<UpdateWorkspaceInput, WorkspaceResponseDto> {

    private final WorkspaceService workspaceService;

    public UpdateWorkspaceCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected WorkspaceResponseDto onExecute(UpdateWorkspaceInput input) {
        return workspaceService.update(input.id(), input.request(), input.userId());
    }
}
