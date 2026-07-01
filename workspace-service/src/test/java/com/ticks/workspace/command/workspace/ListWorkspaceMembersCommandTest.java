package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.ListWorkspaceMembersInput;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListWorkspaceMembersCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private ListWorkspaceMembersCommand command;

    @BeforeEach
    void setUp() {
        command = new ListWorkspaceMembersCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsList() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        List<WorkspaceMemberResponseDto> expected = List.of(
                new WorkspaceMemberResponseDto(UUID.randomUUID(), userId, "johndoe", "John Doe", "MEMBER", LocalDateTime.now(), true)
        );

        when(workspaceService.findMembers(workspaceId, userId)).thenReturn(expected);

        List<WorkspaceMemberResponseDto> result = command.execute(new ListWorkspaceMembersInput(workspaceId, userId));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).findMembers(workspaceId, userId);
    }
}
