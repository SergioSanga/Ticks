package com.ticks.workspace.command.workspace;

import com.ticks.workspace.command.input.FindByInviteCodeInput;
import com.ticks.workspace.dto.response.WorkspaceInviteResponseDto;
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
class FindByInviteCodeCommandTest {

    @Mock
    private WorkspaceService workspaceService;

    private FindByInviteCodeCommand command;

    @BeforeEach
    void setUp() {
        command = new FindByInviteCodeCommand(workspaceService);
    }

    @Test
    void executeDelegatesToWorkspaceServiceAndReturnsResponse() {
        String code = "ABC123";
        WorkspaceInviteResponseDto expected = new WorkspaceInviteResponseDto(
                UUID.randomUUID(), "My Team", null, 5
        );

        when(workspaceService.findByInviteCode(code)).thenReturn(expected);

        WorkspaceInviteResponseDto result = command.execute(new FindByInviteCodeInput(code));

        assertThat(result).isSameAs(expected);
        verify(workspaceService).findByInviteCode(code);
    }
}
