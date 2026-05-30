package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CreateWorkspaceCommand extends AbstractCommand {

    private final WorkspaceService workspaceService;

    private UUID userId;
    private WorkspaceRequestDto input;
    private WorkspaceResponseDto response;

    public CreateWorkspaceCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    public void setInput(UUID userId, WorkspaceRequestDto input) {
        this.userId = userId;
        this.input = input;
    }

    public WorkspaceResponseDto getResponse() {
        return response;
    }

    @Override
    protected void onExecute() {
        response = workspaceService.create(input, userId);
    }
}