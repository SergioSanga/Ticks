package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.JoinWorkspaceInput;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import com.ticks.workspace.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JoinWorkspaceCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private JoinWorkspaceCommand command;

    @BeforeEach
    void setUp() {
        command = new JoinWorkspaceCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsResponse() {
        String code = "ABC123";
        UUID userId = UUID.randomUUID();
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                UUID.randomUUID(), "My Team", "my-team", null, code, UUID.randomUUID(), UUID.randomUUID(), 2, LocalDateTime.now(), LocalDateTime.now()
        );

        when(workspaceService.joinWorkspace(code, userId)).thenReturn(expected);

        WorkspaceResponseDto result = command.execute(new JoinWorkspaceInput(code, userId));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).joinWorkspace(code, userId);
    }
}
