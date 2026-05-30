package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class FindAllWorkspacesCommand extends AbstractCommand {

    private final WorkspaceService workspaceService;

    private UUID userId;
    private List<WorkspaceResponseDto> response;

    public FindAllWorkspacesCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    public void setInput(UUID userId) {
        this.userId = userId;
    }

    public List<WorkspaceResponseDto> getResponse() {
        return response;
    }

    @Override
    protected void onExecute() {
        response = workspaceService.findAllByUser(userId);
    }
}