package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.UpdateWorkspaceInput;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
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
class UpdateWorkspaceCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private UpdateWorkspaceCommand command;

    @BeforeEach
    void setUp() {
        command = new UpdateWorkspaceCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceUpdateRequestDto request = new WorkspaceUpdateRequestDto("New Name", null);
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                id, "New Name", "new-name", null, "CODE", userId, userId, 1, LocalDateTime.now(), LocalDateTime.now()
        );

        when(workspaceService.update(id, request, userId)).thenReturn(expected);

        WorkspaceResponseDto result = command.execute(new UpdateWorkspaceInput(id, userId, request));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).update(id, request, userId);
    }
}
