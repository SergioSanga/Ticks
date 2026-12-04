package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.CreateWorkspaceInput;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class CreateWorkspaceCommand extends AbstractCommand<CreateWorkspaceInput, WorkspaceResponseDto> {

    private final WorkspaceService workspaceService;

    public CreateWorkspaceCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected WorkspaceResponseDto onExecute(CreateWorkspaceInput input) {
        return workspaceService.create(input.request(), input.userId());
    }
}
