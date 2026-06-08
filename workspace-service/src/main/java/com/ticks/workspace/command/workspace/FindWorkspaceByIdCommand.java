package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.FindWorkspaceByIdInput;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class FindWorkspaceByIdCommand extends AbstractCommand<FindWorkspaceByIdInput, WorkspaceResponseDto> {

    private final WorkspaceService workspaceService;

    public FindWorkspaceByIdCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected WorkspaceResponseDto onExecute(FindWorkspaceByIdInput input) {
        return workspaceService.findById(input.id(), input.userId());
    }
}
