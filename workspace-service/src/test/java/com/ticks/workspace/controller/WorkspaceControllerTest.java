package com.ticks.workspace.controller;

import com.ticks.workspace.command.input.CreateWorkspaceInput;
import com.ticks.workspace.command.input.DeleteWorkspaceInput;
import com.ticks.workspace.command.input.FindByInviteCodeInput;
import com.ticks.workspace.command.input.FindWorkspaceByIdInput;
import com.ticks.workspace.command.input.JoinWorkspaceInput;
import com.ticks.workspace.command.input.ListWorkspaceMembersInput;
import com.ticks.workspace.command.input.ReactivateMemberInput;
import com.ticks.workspace.command.input.RegenerateInviteCodeInput;
import com.ticks.workspace.command.input.RemoveMemberInput;
import com.ticks.workspace.command.input.UpdateMemberRoleInput;
import com.ticks.workspace.command.input.UpdateWorkspaceInput;
import com.ticks.workspace.command.workspace.CreateWorkspaceCommand;
import com.ticks.workspace.command.workspace.DeleteWorkspaceCommand;
import com.ticks.workspace.command.workspace.FindAllWorkspacesCommand;
import com.ticks.workspace.command.workspace.FindByInviteCodeCommand;
import com.ticks.workspace.command.workspace.FindWorkspaceByIdCommand;
import com.ticks.workspace.command.workspace.JoinWorkspaceCommand;
import com.ticks.workspace.command.workspace.ListWorkspaceMembersCommand;
import com.ticks.workspace.command.workspace.ReactivateMemberCommand;
import com.ticks.workspace.command.workspace.RegenerateInviteCodeCommand;
import com.ticks.workspace.command.workspace.RemoveMemberCommand;
import com.ticks.workspace.command.workspace.SearchWorkspaceMembersCommand;
import com.ticks.workspace.command.workspace.UpdateMemberRoleCommand;
import com.ticks.workspace.command.workspace.UpdateWorkspaceCommand;
import com.ticks.workspace.constants.SecurityConstants;
import com.ticks.workspace.dto.request.UpdateMemberRoleRequestDto;
import com.ticks.workspace.dto.request.WorkspaceRequestDto;
import com.ticks.workspace.dto.request.WorkspaceUpdateRequestDto;
import com.ticks.workspace.dto.response.WorkspaceInviteResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberResponseDto;
import com.ticks.workspace.dto.response.WorkspaceMemberRoleResponseDto;
import com.ticks.workspace.dto.response.WorkspaceResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkspaceControllerTest {

    @Mock
    private CreateWorkspaceCommand createWorkspaceCommand;

    @Mock
    private FindAllWorkspacesCommand findAllWorkspacesCommand;

    @Mock
    private FindWorkspaceByIdCommand findWorkspaceByIdCommand;

    @Mock
    private UpdateWorkspaceCommand updateWorkspaceCommand;

    @Mock
    private DeleteWorkspaceCommand deleteWorkspaceCommand;

    @Mock
    private FindByInviteCodeCommand findByInviteCodeCommand;

    @Mock
    private JoinWorkspaceCommand joinWorkspaceCommand;

    @Mock
    private RegenerateInviteCodeCommand regenerateInviteCodeCommand;

    @Mock
    private ListWorkspaceMembersCommand listWorkspaceMembersCommand;

    @Mock
    private SearchWorkspaceMembersCommand searchWorkspaceMembersCommand;

    @Mock
    private RemoveMemberCommand removeMemberCommand;

    @Mock
    private UpdateMemberRoleCommand updateMemberRoleCommand;

    @Mock
    private ReactivateMemberCommand reactivateMemberCommand;

    private WorkspaceController controller;

    @BeforeEach
    void setUp() {
        controller = new WorkspaceController(
                createWorkspaceCommand, findAllWorkspacesCommand, findWorkspaceByIdCommand,
                updateWorkspaceCommand, deleteWorkspaceCommand, findByInviteCodeCommand,
                joinWorkspaceCommand, regenerateInviteCodeCommand, listWorkspaceMembersCommand,
                searchWorkspaceMembersCommand, removeMemberCommand, updateMemberRoleCommand, reactivateMemberCommand
        );
    }

    @Test
    void createExecutesCommandAndReturnsCreatedResponse() {
        UUID userId = UUID.randomUUID();
        WorkspaceRequestDto request = new WorkspaceRequestDto("My Team", null);
        WorkspaceResponseDto commandResponse = new WorkspaceResponseDto(
                UUID.randomUUID(), "My Team", "my-team", null, "CODE",
                userId, userId, 1, LocalDateTime.now(), LocalDateTime.now()
        );

        when(createWorkspaceCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<WorkspaceResponseDto> response = controller.create(request, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(createWorkspaceCommand).execute(new CreateWorkspaceInput(userId, request));
    }

    @Test
    void findAllExecutesCommandAndReturnsOkResponse() {
        UUID userId = UUID.randomUUID();
        List<WorkspaceResponseDto> commandResponse = List.of();

        when(findAllWorkspacesCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<List<WorkspaceResponseDto>> response = controller.findAll(userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(findAllWorkspacesCommand).execute(userId);
    }

    @Test
    void findByIdExecutesCommandAndReturnsOkResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceResponseDto commandResponse = new WorkspaceResponseDto(
                id, "My Team", "my-team", null, "CODE",
                userId, userId, 1, LocalDateTime.now(), LocalDateTime.now()
        );

        when(findWorkspaceByIdCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<WorkspaceResponseDto> response = controller.findById(id, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(findWorkspaceByIdCommand).execute(new FindWorkspaceByIdInput(id, userId));
    }

    @Test
    void updateExecutesCommandAndReturnsOkResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        WorkspaceUpdateRequestDto request = new WorkspaceUpdateRequestDto("New Name", null);
        WorkspaceResponseDto commandResponse = new WorkspaceResponseDto(
                id, "New Name", "new-name", null, "CODE",
                userId, userId, 1, LocalDateTime.now(), LocalDateTime.now()
        );

        when(updateWorkspaceCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<WorkspaceResponseDto> response = controller.update(id, request, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(updateWorkspaceCommand).execute(new UpdateWorkspaceInput(id, userId, request));
    }

    @Test
    void deleteExecutesCommandAndReturnsNoContentResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.delete(id, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(deleteWorkspaceCommand).execute(new DeleteWorkspaceInput(id, userId));
    }

    @Test
    void findByInviteCodeExecutesCommandAndReturnsOkResponse() {
        String code = "ABC123";
        WorkspaceInviteResponseDto commandResponse = new WorkspaceInviteResponseDto(
                UUID.randomUUID(), "My Team", null, 5
        );

        when(findByInviteCodeCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<WorkspaceInviteResponseDto> response = controller.findByInviteCode(code);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(findByInviteCodeCommand).execute(new FindByInviteCodeInput(code));
    }

    @Test
    void joinExecutesCommandAndReturnsOkResponse() {
        String code = "ABC123";
        UUID userId = UUID.randomUUID();
        WorkspaceResponseDto commandResponse = new WorkspaceResponseDto(
                UUID.randomUUID(), "My Team", "my-team", null, code,
                UUID.randomUUID(), UUID.randomUUID(), 2, LocalDateTime.now(), LocalDateTime.now()
        );

        when(joinWorkspaceCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<WorkspaceResponseDto> response = controller.join(code, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(joinWorkspaceCommand).execute(new JoinWorkspaceInput(code, userId));
    }

    @Test
    void regenerateInviteCodeExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        String newCode = "NEWCODE";

        when(regenerateInviteCodeCommand.execute(any())).thenReturn(newCode);

        ResponseEntity<Map<String, String>> response = controller.regenerateInviteCode(workspaceId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("inviteCode", newCode);
        verify(regenerateInviteCodeCommand).execute(new RegenerateInviteCodeInput(workspaceId, userId));
    }

    @Test
    void listMembersExecutesCommandAndReturnsOkResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        List<WorkspaceMemberResponseDto> commandResponse = List.of();

        when(listWorkspaceMembersCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<List<WorkspaceMemberResponseDto>> response = controller.listMembers(id, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(listWorkspaceMembersCommand).execute(new ListWorkspaceMembersInput(id, userId));
    }

    @Test
    void removeMemberExecutesCommandAndReturnsNoContentResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.removeMember(id, userId, currentUserId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(removeMemberCommand).execute(new RemoveMemberInput(id, userId, currentUserId));
    }

    @Test
    void updateMemberRoleExecutesCommandAndReturnsOkResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();
        UpdateMemberRoleRequestDto request = new UpdateMemberRoleRequestDto("ADMIN");
        WorkspaceMemberRoleResponseDto commandResponse = new WorkspaceMemberRoleResponseDto("ADMIN");

        when(updateMemberRoleCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<WorkspaceMemberRoleResponseDto> response = controller.updateMemberRole(id, userId, request, currentUserId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(updateMemberRoleCommand).execute(new UpdateMemberRoleInput(id, userId, "ADMIN", currentUserId));
    }

    @Test
    void reactivateMemberExecutesCommandAndReturnsOkResponse() {
        UUID id = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID currentUserId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.reactivateMember(id, userId, currentUserId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNull();
        verify(reactivateMemberCommand).execute(new ReactivateMemberInput(id, userId, currentUserId));
    }
}
