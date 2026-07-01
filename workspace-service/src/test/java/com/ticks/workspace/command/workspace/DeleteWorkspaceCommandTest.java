package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.DeleteWorkspaceInput;
import com.ticks.workspace.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DeleteWorkspaceCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private DeleteWorkspaceCommand command;

    @BeforeEach
    void setUp() {
        command = new DeleteWorkspaceCommand(workspaceService);
    }

    @Test
    void executeDelegatesDeleteToWorkspaceService() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        command.execute(new DeleteWorkspaceInput(id, userId));

        verify(workspaceService).delete(id, userId);
    }
}
