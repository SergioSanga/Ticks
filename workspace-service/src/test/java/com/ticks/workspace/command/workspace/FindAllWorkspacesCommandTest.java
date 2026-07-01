package com.ticks.workspace.command.workspace;

import com.ticks.workspace.dto.response.WorkspaceResponseDto;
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
class FindAllWorkspacesCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private FindAllWorkspacesCommand command;

    @BeforeEach
    void setUp() {
        command = new FindAllWorkspacesCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsList() {
        UUID userId = UUID.randomUUID();
        List<WorkspaceResponseDto> expected = List.of(
                new WorkspaceResponseDto(UUID.randomUUID(), "Team A", "team-a", null, "CODE1", userId, userId, 2, LocalDateTime.now(), LocalDateTime.now())
        );

        when(workspaceService.findAllByUser(userId)).thenReturn(expected);

        List<WorkspaceResponseDto> result = command.execute(userId);

        assertThat(result).isSameAs(expected);
        verify(workspaceService).findAllByUser(userId);
    }
}
