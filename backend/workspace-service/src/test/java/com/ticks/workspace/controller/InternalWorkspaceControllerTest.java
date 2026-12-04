package com.ticks.workspace.controller;

import com.ticks.workspace.command.input.GetMemberRoleInput;
import com.ticks.workspace.command.input.GetWorkspaceMemberIdsInput;
import com.ticks.workspace.command.workspace.GetMemberRoleCommand;
import com.ticks.workspace.command.workspace.GetWorkspaceMemberIdsCommand;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.enums.WorkspaceRole;
import com.ticks.workspace.exception.ForbiddenException;
import com.ticks.workspace.exception.NotFoundException;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InternalWorkspaceControllerTest {

    @Mock
    private GetMemberRoleCommand getMemberRoleCommand;

    @Mock
    private GetWorkspaceMemberIdsCommand getWorkspaceMemberIdsCommand;

    private InternalWorkspaceController controller;

    @BeforeEach
    void setUp() {
        controller = new InternalWorkspaceController(getMemberRoleCommand, getWorkspaceMemberIdsCommand);
    }

    @Test
    void getMemberRoleReturnsOwnerWhenUserIsCreator() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        var expectedDto = new WorkspaceMemberRoleResponseDto(WorkspaceRole.OWNER.name());

        when(getMemberRoleCommand.execute(new GetMemberRoleInput(workspaceId, userId)))
                .thenReturn(expectedDto);

        ResponseEntity<WorkspaceMemberRoleResponseDto> response = controller.getMemberRole(workspaceId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expectedDto);
        verify(getMemberRoleCommand).execute(new GetMemberRoleInput(workspaceId, userId));
    }

    @Test
    void getMemberRoleReturnsRoleWhenUserIsMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        var expectedDto = new WorkspaceMemberRoleResponseDto(WorkspaceRole.MEMBER.name());

        when(getMemberRoleCommand.execute(new GetMemberRoleInput(workspaceId, userId)))
                .thenReturn(expectedDto);

        ResponseEntity<WorkspaceMemberRoleResponseDto> response = controller.getMemberRole(workspaceId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(expectedDto);
    }

    @Test
    void getMemberRoleThrows403WhenUserIsNotMember() {
        when(getMemberRoleCommand.execute(any()))
                .thenThrow(new ForbiddenException("error.workspace.access_denied"));

        assertThatThrownBy(() -> controller.getMemberRole(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("error.workspace.access_denied");
    }

    @Test
    void getMemberRoleThrows404WhenWorkspaceNotFound() {
        when(getMemberRoleCommand.execute(any()))
                .thenThrow(new NotFoundException("error.workspace.not_found"));

        assertThatThrownBy(() -> controller.getMemberRole(UUID.randomUUID(), UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("error.workspace.not_found");
    }
}
