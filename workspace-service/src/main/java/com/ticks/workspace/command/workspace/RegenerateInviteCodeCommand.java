package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.RegenerateInviteCodeInput;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class RegenerateInviteCodeCommand extends AbstractCommand<RegenerateInviteCodeInput, String> {

    private final WorkspaceService workspaceService;

    public RegenerateInviteCodeCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected String onExecute(RegenerateInviteCodeInput input) {
        return workspaceService.regenerateInviteCode(input.workspaceId(), input.userId());
    }
}
