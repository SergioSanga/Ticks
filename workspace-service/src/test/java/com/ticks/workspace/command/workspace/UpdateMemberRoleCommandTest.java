package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.UpdateMemberRoleInput;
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
class UpdateMemberRoleCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private UpdateMemberRoleCommand command;

    @BeforeEach
    void setUp() {
        command = new UpdateMemberRoleCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        String newRole = "ADMIN";
        UUID userId = UUID.randomUUID();
        WorkspaceMemberRoleResponseDto expected = new WorkspaceMemberRoleResponseDto(newRole);

        when(workspaceService.updateMemberRole(workspaceId, targetUserId, newRole, userId)).thenReturn(expected);

        WorkspaceMemberRoleResponseDto result = command.execute(
                new UpdateMemberRoleInput(workspaceId, targetUserId, newRole, userId));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).updateMemberRole(workspaceId, targetUserId, newRole, userId);
    }
}
