package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class UpdateWorkspaceCommand extends AbstractCommand {

    private final WorkspaceService workspaceService;

    private UUID id;
    private UUID userId;
    private WorkspaceUpdateRequestDto input;
    private WorkspaceResponseDto response;

    public UpdateWorkspaceCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    public void setInput(UUID id, UUID userId, WorkspaceUpdateRequestDto input) {
        this.id = id;
        this.userId = userId;
        this.input = input;
    }

    public WorkspaceResponseDto getResponse() {
        return response;
    }

    @Override
    protected void onExecute() {
        response = workspaceService.update(id, input, userId);
    }
}