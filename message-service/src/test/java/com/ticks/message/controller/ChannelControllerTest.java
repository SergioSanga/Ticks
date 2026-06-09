package com.ticks.message.controller;

import com.ticks.message.command.channel.CreateChannelCommand;
import com.ticks.message.command.channel.DeleteChannelCommand;
import com.ticks.message.command.channel.GetAllChannelsCommand;
import com.ticks.message.command.channel.GetChannelCommand;
import com.ticks.message.command.channel.GetChannelMembersCommand;
import com.ticks.message.command.channel.InviteChannelMembersCommand;
import com.ticks.message.command.channel.JoinChannelCommand;
import com.ticks.message.command.channel.SetFavoriteChannelCommand;
import com.ticks.message.command.channel.LeaveChannelCommand;
import com.ticks.message.command.channel.PatchChannelCommand;
import com.ticks.message.command.channel.UpdateMemberRoleCommand;
import com.ticks.message.command.channel.UpdateChannelCommand;
import com.ticks.message.command.channel.UpdateChannelVisibilityCommand;
import com.ticks.message.command.input.CreateChannelInput;
import com.ticks.message.command.input.DeleteChannelInput;
import com.ticks.message.command.input.GetAllChannelsInput;
import com.ticks.message.command.input.GetChannelInput;
import com.ticks.message.command.input.GetChannelMembersInput;
import com.ticks.message.command.input.InviteChannelMembersInput;
import com.ticks.message.command.input.JoinChannelInput;
import com.ticks.message.command.input.SetFavoriteChannelInput;
import com.ticks.message.command.input.LeaveChannelInput;
import com.ticks.message.command.input.PatchChannelInput;
import com.ticks.message.command.input.UpdateMemberRoleInput;
import com.ticks.message.command.input.UpdateChannelInput;
import com.ticks.message.command.input.UpdateChannelVisibilityInput;
import com.ticks.message.dto.request.ChannelCreateRequestDto;
import com.ticks.message.dto.request.ChannelPatchRequestDto;
import com.ticks.message.dto.request.ChannelUpdateRequestDto;
import com.ticks.message.dto.request.ChannelVisibilityRequestDto;
import com.ticks.message.dto.request.InviteUsersToChannelRequestDto;
import com.ticks.message.dto.request.LeaveChannelRequestDto;
import com.ticks.message.dto.request.UpdateMemberRoleRequestDto;
import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.response.InviteChannelMembersResponseDto;
import com.ticks.message.entity.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChannelControllerTest {

    @Mock
    private CreateChannelCommand createChannelCommand;

    @Mock
    private UpdateChannelCommand updateChannelCommand;

    @Mock
    private DeleteChannelCommand deleteChannelCommand;

    @Mock
    private GetChannelCommand getChannelCommand;

    @Mock
    private GetAllChannelsCommand getAllChannelsCommand;

    @Mock
    private PatchChannelCommand patchChannelCommand;

    @Mock
    private UpdateChannelVisibilityCommand updateChannelVisibilityCommand;

    @Mock
    private GetChannelMembersCommand getChannelMembersCommand;

    @Mock
    private SetFavoriteChannelCommand setFavoriteChannelCommand;

    @Mock
    private UpdateMemberRoleCommand updateMemberRoleCommand;

    @Mock
    private InviteChannelMembersCommand inviteChannelMembersCommand;

    @Mock
    private JoinChannelCommand joinChannelCommand;

    @Mock
    private LeaveChannelCommand leaveChannelCommand;

    private ChannelController controller;

    @BeforeEach
    void setUp() {
        controller = new ChannelController(
                createChannelCommand,
                updateChannelCommand,
                deleteChannelCommand,
                getChannelCommand,
                getAllChannelsCommand,
                patchChannelCommand,
                updateChannelVisibilityCommand,
                getChannelMembersCommand,
                setFavoriteChannelCommand,
                updateMemberRoleCommand,
                inviteChannelMembersCommand,
                joinChannelCommand,
                leaveChannelCommand
        );
    }

    @Test
    void getAllExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, creatorId, createdAt, createdAt
        );

        when(getAllChannelsCommand.execute(any())).thenReturn(List.of(commandResponse));

        ResponseEntity<List<ChannelResponseDto>> response = controller.getAll(workspaceId, userId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsExactly(commandResponse);
        verify(getAllChannelsCommand).execute(new GetAllChannelsInput(workspaceId, userId));
    }

    @Test
    void getExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, creatorId, createdAt, createdAt
        );

        when(getChannelCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.get(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(getChannelCommand).execute(new GetChannelInput(workspaceId, channelId, userId));
    }

    @Test
    void createExecutesCommandAndReturnsCreatedResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime createdAt = LocalDateTime.now();
        ChannelCreateRequestDto request = new ChannelCreateRequestDto("Engineering", "Team coordination", Channel.ChannelType.PUBLIC);
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "Engineering", "Team coordination",
                Channel.ChannelType.PUBLIC, creatorId, createdAt, createdAt
        );

        when(createChannelCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.create(workspaceId, creatorId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getHeaders().getLocation()).hasToString("/channels/" + channelId);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(createChannelCommand).execute(new CreateChannelInput(workspaceId, creatorId, request));
    }

    @Test
    void updateExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelUpdateRequestDto request = new ChannelUpdateRequestDto("Product", "Product planning", Channel.ChannelType.PRIVATE);
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "Product", "Product planning",
                Channel.ChannelType.PRIVATE, userId, updatedAt, updatedAt
        );

        when(updateChannelCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.update(workspaceId, userId, "ADMIN", channelId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(updateChannelCommand).execute(new UpdateChannelInput(workspaceId, channelId, userId, "ADMIN", request));
    }

    @Test
    void patchExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelPatchRequestDto request = new ChannelPatchRequestDto("Product", null, Channel.ChannelType.PRIVATE);
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "Product", "Team coordination",
                Channel.ChannelType.PRIVATE, userId, updatedAt, updatedAt
        );

        when(patchChannelCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.patch(workspaceId, userId, "ADMIN", channelId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(patchChannelCommand).execute(new PatchChannelInput(workspaceId, channelId, userId, "ADMIN", request));
    }

    @Test
    void updateVisibilityExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LocalDateTime updatedAt = LocalDateTime.now();
        ChannelVisibilityRequestDto request = new ChannelVisibilityRequestDto(Channel.ChannelType.PRIVATE);
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "Product", "Team coordination",
                Channel.ChannelType.PRIVATE, userId, updatedAt, updatedAt
        );

        when(updateChannelVisibilityCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.updateVisibility(workspaceId, userId, "ADMIN", channelId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(updateChannelVisibilityCommand).execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, "ADMIN", request));
    }

    @Test
    void deleteExecutesCommandAndReturnsNoContentResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.delete(workspaceId, userId, "ADMIN", channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(deleteChannelCommand).execute(new DeleteChannelInput(workspaceId, channelId, userId, "ADMIN"));
    }

    @Test
    void inviteMembersExecutesCommandAndReturnsCreatedResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        InviteUsersToChannelRequestDto request = new InviteUsersToChannelRequestDto(List.of(UUID.randomUUID(), UUID.randomUUID()));
        ChannelResponseDto channelResponse = new ChannelResponseDto(
                channelId, workspaceId, "engineering", null,
                Channel.ChannelType.PUBLIC, creatorId, now, now
        );
        InviteChannelMembersResponseDto commandResponse = new InviteChannelMembersResponseDto(channelResponse, List.of(), Set.of());

        when(inviteChannelMembersCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<InviteChannelMembersResponseDto> response = controller.inviteMembers(workspaceId, userId, "ADMIN", channelId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(inviteChannelMembersCommand).execute(new InviteChannelMembersInput(workspaceId, channelId, userId, "ADMIN", request));
    }

    @Test
    void getMembersExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        ChannelMemberResponseDto member = new ChannelMemberResponseDto(userId, null, null);
        List<ChannelMemberResponseDto> members = List.of(member);

        when(getChannelMembersCommand.execute(any())).thenReturn(members);

        ResponseEntity<List<ChannelMemberResponseDto>> response = controller.getMembers(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(members);
        verify(getChannelMembersCommand).execute(new GetChannelMembersInput(workspaceId, channelId, userId));
    }

    @Test
    void joinExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "engineering", null,
                Channel.ChannelType.PUBLIC, creatorId, now, now
        );

        when(joinChannelCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.join(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(joinChannelCommand).execute(new JoinChannelInput(workspaceId, channelId, userId));
    }

    @Test
    void leaveExecutesCommandWithOptionalBodyAndReturnsNoContentResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        LeaveChannelRequestDto request = new LeaveChannelRequestDto(null);

        ResponseEntity<Void> response = controller.leave(workspaceId, userId, channelId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(leaveChannelCommand).execute(new LeaveChannelInput(workspaceId, channelId, userId, request));
    }

    @Test
    void leaveWithNullBodyExecutesCommandAndReturnsNoContentResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        ResponseEntity<Void> response = controller.leave(workspaceId, userId, channelId, null);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(response.getBody()).isNull();
        verify(leaveChannelCommand).execute(new LeaveChannelInput(workspaceId, channelId, userId, null));
    }

    @Test
    void favoriteExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "engineering", null,
                Channel.ChannelType.PUBLIC, creatorId, now, now
        );

        when(setFavoriteChannelCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.favorite(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(setFavoriteChannelCommand).execute(new SetFavoriteChannelInput(workspaceId, channelId, userId, true));
    }

    @Test
    void unfavoriteExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        LocalDateTime now = LocalDateTime.now();
        ChannelResponseDto commandResponse = new ChannelResponseDto(
                channelId, workspaceId, "engineering", null,
                Channel.ChannelType.PUBLIC, creatorId, now, now
        );

        when(setFavoriteChannelCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelResponseDto> response = controller.unfavorite(workspaceId, userId, channelId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(setFavoriteChannelCommand).execute(new SetFavoriteChannelInput(workspaceId, channelId, userId, false));
    }

    @Test
    void updateMemberRoleExecutesCommandAndReturnsOkResponse() {
        UUID workspaceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UpdateMemberRoleRequestDto request = new UpdateMemberRoleRequestDto(null);
        ChannelMemberResponseDto commandResponse = new ChannelMemberResponseDto(targetUserId, null, null);

        when(updateMemberRoleCommand.execute(any())).thenReturn(commandResponse);

        ResponseEntity<ChannelMemberResponseDto> response = controller.updateMemberRole(
                workspaceId, userId, channelId, targetUserId, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isSameAs(commandResponse);
        verify(updateMemberRoleCommand).execute(new UpdateMemberRoleInput(
                workspaceId, channelId, userId, targetUserId, request));
    }
}
