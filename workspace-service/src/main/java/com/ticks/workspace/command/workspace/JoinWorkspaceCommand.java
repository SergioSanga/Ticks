package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.JoinWorkspaceInput;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class JoinWorkspaceCommand extends AbstractCommand<JoinWorkspaceInput, WorkspaceResponseDto> {

    private final WorkspaceService workspaceService;

    public JoinWorkspaceCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected WorkspaceResponseDto onExecute(JoinWorkspaceInput input) {
        return workspaceService.joinWorkspace(input.code(), input.userId());
    }
}
