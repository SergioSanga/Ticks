package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public final class FindAllWorkspacesCommand extends AbstractCommand<UUID, List<WorkspaceResponseDto>> {

    private final WorkspaceService workspaceService;

    public FindAllWorkspacesCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected List<WorkspaceResponseDto> onExecute(UUID userId) {
        return workspaceService.findAllByUser(userId);
    }
}
