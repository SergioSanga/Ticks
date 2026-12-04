package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.FindWorkspaceByIdInput;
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
class FindWorkspaceByIdCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private FindWorkspaceByIdCommand command;

    @BeforeEach
    void setUp() {
        command = new FindWorkspaceByIdCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                id, "My Team", "my-team", null, "CODE", userId, userId, 1, LocalDateTime.now(), LocalDateTime.now()
        );

        when(workspaceService.findById(id, userId)).thenReturn(expected);

        WorkspaceResponseDto result = command.execute(new FindWorkspaceByIdInput(id, userId));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).findById(id, userId);
    }
}
