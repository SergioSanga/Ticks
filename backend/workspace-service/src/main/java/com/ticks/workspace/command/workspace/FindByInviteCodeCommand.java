package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.FindByInviteCodeInput;
import com.ticks.workspace.dto.response.WorkspaceInviteResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;

@Service
public final class FindByInviteCodeCommand extends AbstractCommand<FindByInviteCodeInput, WorkspaceInviteResponseDto> {

    private final WorkspaceService workspaceService;

    public FindByInviteCodeCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected WorkspaceInviteResponseDto onExecute(FindByInviteCodeInput input) {
        return workspaceService.findByInviteCode(input.code());
    }
}
