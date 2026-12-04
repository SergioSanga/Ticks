package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.RemoveMemberInput;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class RemoveMemberCommand extends AbstractCommand<RemoveMemberInput, Void> {

    private final WorkspaceService workspaceService;

    public RemoveMemberCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected Void onExecute(RemoveMemberInput input) {
        workspaceService.removeMember(input.workspaceId(), input.targetUserId(), input.userId());
        return null;
    }
}
