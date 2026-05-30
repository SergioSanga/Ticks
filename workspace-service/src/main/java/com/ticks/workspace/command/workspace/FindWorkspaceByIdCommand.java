package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class FindWorkspaceByIdCommand extends AbstractCommand {

    private final WorkspaceService workspaceService;

    private UUID id;
    private UUID userId;
    private WorkspaceResponseDto response;

    public FindWorkspaceByIdCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    public void setInput(UUID id, UUID userId) {
        this.id = id;
        this.userId = userId;
    }

    public WorkspaceResponseDto getResponse() {
        return response;
    }

    @Override
    protected void onExecute() {
        response = workspaceService.findById(id, userId);
    }
}