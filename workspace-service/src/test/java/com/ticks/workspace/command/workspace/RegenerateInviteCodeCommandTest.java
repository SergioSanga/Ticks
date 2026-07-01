package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.RegenerateInviteCodeInput;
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
class RegenerateInviteCodeCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private RegenerateInviteCodeCommand command;

    @BeforeEach
    void setUp() {
        command = new RegenerateInviteCodeCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsNewCode() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String expected = "NEWCODE";

        when(workspaceService.regenerateInviteCode(workspaceId, userId)).thenReturn(expected);

        String result = command.execute(new RegenerateInviteCodeInput(workspaceId, userId));

        assertThat(result).isEqualTo(expected);
        verify(workspaceService).regenerateInviteCode(workspaceId, userId);
    }
}
