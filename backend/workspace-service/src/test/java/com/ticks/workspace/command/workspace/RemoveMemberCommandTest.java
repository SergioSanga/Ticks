package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.RemoveMemberInput;
import com.ticks.workspace.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RemoveMemberCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private RemoveMemberCommand command;

    @BeforeEach
    void setUp() {
        command = new RemoveMemberCommand(workspaceService);
    }

    @Test
    void executeDelegatesRemoveMemberToWorkspaceService() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        command.execute(new RemoveMemberInput(workspaceId, targetUserId, userId));

        verify(workspaceService).removeMember(workspaceId, targetUserId, userId);
    }
}
