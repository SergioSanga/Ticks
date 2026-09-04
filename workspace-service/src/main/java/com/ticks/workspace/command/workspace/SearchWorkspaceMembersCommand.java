package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.AbstractCommand;
import com.ticks.workspace.command.input.SearchWorkspaceMembersInput;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public final class SearchWorkspaceMembersCommand extends AbstractCommand<SearchWorkspaceMembersInput, List<WorkspaceMemberResponseDto>> {

    private final WorkspaceService workspaceService;

    public SearchWorkspaceMembersCommand(WorkspaceService workspaceService) {
        this.workspaceService = workspaceService;
    }

    @Override
    protected List<WorkspaceMemberResponseDto> onExecute(SearchWorkspaceMembersInput input) {
        return workspaceService.searchMembers(input.workspaceId(), input.userId(), input.query(), input.limit());
    }
}
