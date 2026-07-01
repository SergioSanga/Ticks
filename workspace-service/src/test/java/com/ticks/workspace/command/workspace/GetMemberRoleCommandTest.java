package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.GetMemberRoleInput;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetMemberRoleCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private GetMemberRoleCommand command;

    @BeforeEach
    void setUp() {
        command = new GetMemberRoleCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsRole() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceMemberRoleResponseDto expected = new WorkspaceMemberRoleResponseDto("MEMBER");

        when(workspaceService.getMemberRole(workspaceId, userId)).thenReturn(expected);

        WorkspaceMemberRoleResponseDto result = command.execute(new GetMemberRoleInput(workspaceId, userId));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).getMemberRole(workspaceId, userId);
    }
}
