package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.UpdateMemberRoleInput;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class UpdateMemberRoleCommand extends AbstractCommand<UpdateMemberRoleInput, WorkspaceMemberRoleResponseDto> {

    private final WorkspaceService workspaceService;

    public UpdateMemberRoleCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected WorkspaceMemberRoleResponseDto onExecute(UpdateMemberRoleInput input) {
        return workspaceService.updateMemberRole(input.workspaceId(), input.targetUserId(), input.newRole(), input.userId());
    }
}