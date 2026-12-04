package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.ListWorkspaceMembersInput;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public final class ListWorkspaceMembersCommand extends AbstractCommand<ListWorkspaceMembersInput, List<WorkspaceMemberResponseDto>> {

    private final WorkspaceService workspaceService;

    public ListWorkspaceMembersCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected List<WorkspaceMemberResponseDto> onExecute(ListWorkspaceMembersInput input) {
        return workspaceService.findMembers(input.workspaceId(), input.userId());
    }
}
