package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.GetMemberRoleInput;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class GetMemberRoleCommand extends AbstractCommand<GetMemberRoleInput, WorkspaceMemberRoleResponseDto> {

    private final WorkspaceService workspaceService;

    public GetMemberRoleCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected WorkspaceMemberRoleResponseDto onExecute(GetMemberRoleInput input) {
        return workspaceService.getMemberRole(input.workspaceId(), input.userId());
    }
}
