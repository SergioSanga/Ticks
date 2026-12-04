package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.GetWorkspaceMemberIdsInput;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public final class GetWorkspaceMemberIdsCommand extends AbstractCommand<GetWorkspaceMemberIdsInput, List<UUID>> {

    private final WorkspaceService workspaceService;

    public GetWorkspaceMemberIdsCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected List<UUID> onExecute(GetWorkspaceMemberIdsInput input) {
        return workspaceService.getWorkspaceMemberIds(input.workspaceId());
    }
}