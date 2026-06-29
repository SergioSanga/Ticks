package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.ReactivateMemberInput;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class ReactivateMemberCommand extends AbstractCommand<ReactivateMemberInput, Void> {

    private final WorkspaceService workspaceService;

    public ReactivateMemberCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected Void onExecute(ReactivateMemberInput input) {
        workspaceService.reactivateMember(input.workspaceId(), input.targetUserId(), input.userId());
        return null;
    }
}
