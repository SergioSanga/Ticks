package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.ReactivateMemberInput;
import com.ticks.workspace.service.WorkspaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ReactivateMemberCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private ReactivateMemberCommand command;

    @BeforeEach
    void setUp() {
        command = new ReactivateMemberCommand(workspaceService);
    }

    @Test
    void executeDelegatesReactivateMemberToWorkspaceService() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        command.execute(new ReactivateMemberInput(workspaceId, targetUserId, userId));

        verify(workspaceService).reactivateMember(workspaceId, targetUserId, userId);
    }
}
