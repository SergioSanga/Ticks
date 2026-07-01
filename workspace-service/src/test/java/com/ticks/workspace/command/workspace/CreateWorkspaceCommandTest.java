package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.CreateWorkspaceInput;
import com.ticks.workspace.dto.request.WorkspaceRequestDto;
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
class CreateWorkspaceCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private CreateWorkspaceCommand command;

    @BeforeEach
    void setUp() {
        command = new CreateWorkspaceCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsResponse() {
        UUID userId = UUID.randomUUID();
        WorkspaceRequestDto request = new WorkspaceRequestDto("My Team", "https://example.com/icon.png");
        WorkspaceResponseDto expected = new WorkspaceResponseDto(
                UUID.randomUUID(), "My Team", "my-team", null,
                "INVITE123", userId, userId, 1, LocalDateTime.now(), LocalDateTime.now()
        );

        when(workspaceService.create(request, userId)).thenReturn(expected);

        WorkspaceResponseDto result = command.execute(new CreateWorkspaceInput(userId, request));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).create(request, userId);
    }
}
