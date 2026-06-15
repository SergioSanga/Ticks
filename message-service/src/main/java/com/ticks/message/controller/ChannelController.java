package com.ticks.message.controller;

import com.ticks.message.command.channel.CreateChannelCommand;
import com.ticks.message.command.channel.DeleteChannelCommand;
import com.ticks.message.command.channel.GetAllChannelsCommand;
import com.ticks.message.command.channel.GetChannelCommand;
import com.ticks.message.command.channel.GetChannelMembersCommand;
import com.ticks.message.command.channel.InviteChannelMembersCommand;
import com.ticks.message.command.channel.JoinChannelCommand;
import com.ticks.message.command.channel.LeaveChannelCommand;
import com.ticks.message.command.channel.PatchChannelCommand;
import com.ticks.message.command.channel.SetFavoriteChannelCommand;
import com.ticks.message.command.channel.UpdateChannelCommand;
import com.ticks.message.command.channel.UpdateMemberRoleCommand;
import com.ticks.message.command.channel.UpdateChannelVisibilityCommand;
import com.ticks.message.command.input.CreateChannelInput;
import com.ticks.message.command.input.DeleteChannelInput;
import com.ticks.message.command.input.GetAllChannelsInput;
import com.ticks.message.command.input.GetChannelInput;
import com.ticks.message.command.input.GetChannelMembersInput;
import com.ticks.message.command.input.InviteChannelMembersInput;
import com.ticks.message.command.input.JoinChannelInput;
import com.ticks.message.command.input.LeaveChannelInput;
import com.ticks.message.command.input.PatchChannelInput;
import com.ticks.message.command.input.SetFavoriteChannelInput;
import com.ticks.message.command.input.UpdateChannelInput;
import com.ticks.message.command.input.UpdateChannelVisibilityInput;
import com.ticks.message.command.input.UpdateMemberRoleInput;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.CHANNELS)
@Tag(name = "Channels", description = "Channel management endpoints")
@SecurityRequirement(name = OpenApiConfig.USER_ID_SECURITY_SCHEME)
public class ChannelController {

    private final CreateChannelCommand createChannelCommand;
    private final UpdateChannelCommand updateChannelCommand;
    private final DeleteChannelCommand deleteChannelCommand;
    private final GetChannelCommand getChannelCommand;
    private final GetAllChannelsCommand getAllChannelsCommand;
    private final PatchChannelCommand patchChannelCommand;
    private final UpdateChannelVisibilityCommand updateChannelVisibilityCommand;
    private final GetChannelMembersCommand getChannelMembersCommand;
    private final SetFavoriteChannelCommand setFavoriteChannelCommand;
    private final UpdateMemberRoleCommand updateMemberRoleCommand;
    private final InviteChannelMembersCommand inviteChannelMembersCommand;
    private final JoinChannelCommand joinChannelCommand;
    private final LeaveChannelCommand leaveChannelCommand;

    public ChannelController(CreateChannelCommand createChannelCommand,
                             UpdateChannelCommand updateChannelCommand,
                             DeleteChannelCommand deleteChannelCommand,
                             GetChannelCommand getChannelCommand,
                             GetAllChannelsCommand getAllChannelsCommand,
                             PatchChannelCommand patchChannelCommand,
                             UpdateChannelVisibilityCommand updateChannelVisibilityCommand,
                             GetChannelMembersCommand getChannelMembersCommand,
                             SetFavoriteChannelCommand setFavoriteChannelCommand,
                             UpdateMemberRoleCommand updateMemberRoleCommand,
                             InviteChannelMembersCommand inviteChannelMembersCommand,
                             JoinChannelCommand joinChannelCommand,
                             LeaveChannelCommand leaveChannelCommand) {
        this.createChannelCommand = createChannelCommand;
        this.updateChannelCommand = updateChannelCommand;
        this.deleteChannelCommand = deleteChannelCommand;
        this.getChannelCommand = getChannelCommand;
        this.getAllChannelsCommand = getAllChannelsCommand;
        this.patchChannelCommand = patchChannelCommand;
        this.updateChannelVisibilityCommand = updateChannelVisibilityCommand;
        this.getChannelMembersCommand = getChannelMembersCommand;
        this.setFavoriteChannelCommand = setFavoriteChannelCommand;
        this.updateMemberRoleCommand = updateMemberRoleCommand;
        this.inviteChannelMembersCommand = inviteChannelMembersCommand;
        this.joinChannelCommand = joinChannelCommand;
        this.leaveChannelCommand = leaveChannelCommand;
    }

    @GetMapping
    @Operation(summary = "Get all channels", description = "Fetches all channels in the current workspace.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Channels found"),
            @ApiResponse(responseCode = "400", description = "Invalid request header")
    })
    public ResponseEntity<List<ChannelResponseDto>> getAll(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId) {
        return ResponseEntity.ok(getAllChannelsCommand.execute(new GetAllChannelsInput(workspaceId, userId)));
    }

    @GetMapping(ApiRoutes.CHANNEL_BY_ID)
    @Operation(summary = "Get a channel", description = "Fetches a channel by workspace and channel identifier.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Channel found"),
            @ApiResponse(responseCode = "400", description = "Invalid request header"),
            @ApiResponse(responseCode = "404", description = "Channel not found")
    })
    public ResponseEntity<ChannelResponseDto> get(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId) {
        return ResponseEntity.ok(getChannelCommand.execute(new GetChannelInput(workspaceId, channelId, userId)));
    }

    @PostMapping
    @Operation(summary = "Create a channel", description = "Creates a new channel in the current workspace.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Channel created"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "409", description = "Channel name already exists")
    })
    public ResponseEntity<ChannelResponseDto> create(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID creatorId,
            @Valid @RequestBody ChannelCreateRequestDto request) {
        ChannelResponseDto response = createChannelCommand.execute(new CreateChannelInput(workspaceId, creatorId, request));
        return ResponseEntity.created(URI.create("/channels/" + response.id())).body(response);
    }

    @PutMapping(ApiRoutes.CHANNEL_BY_ID)
    @Operation(summary = "Update a channel", description = "Updates a channel when the user has an allowed workspace role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Channel updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "User is not allowed to edit the channel"),
            @ApiResponse(responseCode = "404", description = "Channel not found"),
            @ApiResponse(responseCode = "409", description = "Channel name already exists")
    })
    public ResponseEntity<ChannelResponseDto> update(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.HEADER, description = "Workspace role for authorization", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ROLE_HEADER) String workspaceRole,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId,
            @Valid @RequestBody ChannelUpdateRequestDto request) {
        return ResponseEntity.ok(updateChannelCommand.execute(new UpdateChannelInput(workspaceId, channelId, userId, workspaceRole, request)));
    }

    @PatchMapping(ApiRoutes.CHANNEL_BY_ID)
    @Operation(summary = "Patch a channel", description = "Partially updates a channel when the user has an allowed workspace role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Channel updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "User is not allowed to edit the channel"),
            @ApiResponse(responseCode = "404", description = "Channel not found"),
            @ApiResponse(responseCode = "409", description = "Channel name already exists")
    })
    public ResponseEntity<ChannelResponseDto> patch(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.HEADER, description = "Workspace role for authorization", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ROLE_HEADER) String workspaceRole,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId,
            @Valid @RequestBody ChannelPatchRequestDto request) {
        return ResponseEntity.ok(patchChannelCommand.execute(new PatchChannelInput(workspaceId, channelId, userId, workspaceRole, request)));
    }

    @PatchMapping(ApiRoutes.CHANNEL_VISIBILITY)
    @Operation(summary = "Update channel visibility", description = "Updates only the visibility of a channel when the user has an allowed workspace role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Channel visibility updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "User is not allowed to edit the channel"),
            @ApiResponse(responseCode = "404", description = "Channel not found"),
            @ApiResponse(responseCode = "409", description = "Channel name already exists")
    })
    public ResponseEntity<ChannelResponseDto> updateVisibility(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.HEADER, description = "Workspace role for authorization", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ROLE_HEADER) String workspaceRole,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId,
            @Valid @RequestBody ChannelVisibilityRequestDto request) {
        return ResponseEntity.ok(updateChannelVisibilityCommand.execute(new UpdateChannelVisibilityInput(workspaceId, channelId, userId, workspaceRole, request)));
    }

    @DeleteMapping(ApiRoutes.CHANNEL_BY_ID)
    @Operation(summary = "Delete a channel", description = "Soft-deletes a channel and its messages when the user has an allowed workspace role.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Channel deleted"),
            @ApiResponse(responseCode = "403", description = "User is not allowed to delete the channel"),
            @ApiResponse(responseCode = "404", description = "Channel not found")
    })
    public ResponseEntity<Void> delete(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.HEADER, description = "Workspace role for authorization", required = false)
            @RequestHeader(value = SecurityConstants.WORKSPACE_ROLE_HEADER, required = false) String workspaceRole,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId) {
        deleteChannelCommand.execute(new DeleteChannelInput(workspaceId, channelId, userId, workspaceRole));
        return ResponseEntity.noContent().build();
    }

    @PostMapping(ApiRoutes.CHANNEL_MEMBERS)
    @Operation(summary = "Invite users to a channel", description = "Invites users to a channel. For private channels, requires ADMIN or OWNER role.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Users invited successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "Not allowed to invite users"),
            @ApiResponse(responseCode = "404", description = "Channel not found")
    })
    public ResponseEntity<InviteChannelMembersResponseDto> inviteMembers(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.HEADER, description = "Workspace role for authorization", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ROLE_HEADER) String workspaceRole,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId,
            @Valid @RequestBody InviteUsersToChannelRequestDto request) {
        InviteChannelMembersResponseDto response = inviteChannelMembersCommand.execute(
                new InviteChannelMembersInput(workspaceId, channelId, userId, workspaceRole, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(ApiRoutes.CHANNEL_FAVORITE)
    @Operation(summary = "Favorite a channel", description = "Marks a channel as favorited for the current user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Channel favorited"),
            @ApiResponse(responseCode = "400", description = "Invalid request header"),
            @ApiResponse(responseCode = "403", description = "User is not a member of this channel"),
            @ApiResponse(responseCode = "404", description = "Channel not found")
    })
    public ResponseEntity<ChannelResponseDto> favorite(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId) {
        return ResponseEntity.ok(setFavoriteChannelCommand.execute(new SetFavoriteChannelInput(workspaceId, channelId, userId, true)));
    }

    @DeleteMapping(ApiRoutes.CHANNEL_FAVORITE)
    @Operation(summary = "Unfavorite a channel", description = "Removes the favorite mark from a channel for the current user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Channel unfavorited"),
            @ApiResponse(responseCode = "400", description = "Invalid request header"),
            @ApiResponse(responseCode = "403", description = "User is not a member of this channel"),
            @ApiResponse(responseCode = "404", description = "Channel not found")
    })
    public ResponseEntity<ChannelResponseDto> unfavorite(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId) {
        return ResponseEntity.ok(setFavoriteChannelCommand.execute(new SetFavoriteChannelInput(workspaceId, channelId, userId, false)));
    }

    @PatchMapping(ApiRoutes.CHANNEL_MEMBER_ROLE)
    @Operation(summary = "Update member role", description = "Updates the role of a channel member. Only channel owners can assign roles.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Member role updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "403", description = "Only channel owners can assign roles"),
            @ApiResponse(responseCode = "404", description = "Channel or member not found")
    })
    public ResponseEntity<ChannelMemberResponseDto> updateMemberRole(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId,
            @Parameter(in = ParameterIn.PATH, description = "Target member user identifier", required = true)
            @PathVariable UUID targetUserId,
            @Valid @RequestBody UpdateMemberRoleRequestDto request) {
        return ResponseEntity.ok(updateMemberRoleCommand.execute(
                new UpdateMemberRoleInput(workspaceId, channelId, userId, targetUserId, request)));
    }

    @GetMapping(ApiRoutes.CHANNEL_MEMBERS)
    @Operation(summary = "Get channel members", description = "Fetches members of a channel. For private channels, requires membership.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Members found"),
            @ApiResponse(responseCode = "400", description = "Invalid request header"),
            @ApiResponse(responseCode = "404", description = "Channel not found")
    })
    public ResponseEntity<List<ChannelMemberResponseDto>> getMembers(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId) {
        return ResponseEntity.ok(getChannelMembersCommand.execute(new GetChannelMembersInput(workspaceId, channelId, userId)));
    }

    @PostMapping(ApiRoutes.CHANNEL_JOIN)
    @Operation(summary = "Join a channel", description = "Allows a user to join a public channel directly.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Successfully joined the channel"),
            @ApiResponse(responseCode = "400", description = "Invalid request header"),
            @ApiResponse(responseCode = "403", description = "Cannot join a private channel directly"),
            @ApiResponse(responseCode = "404", description = "Channel not found"),
            @ApiResponse(responseCode = "409", description = "User is already a member")
    })
    public ResponseEntity<ChannelResponseDto> join(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId) {
        return ResponseEntity.ok(joinChannelCommand.execute(new JoinChannelInput(workspaceId, channelId, userId)));
    }

    @PostMapping(ApiRoutes.CHANNEL_LEAVE)
    @Operation(summary = "Leave a channel", description = "Allows a user to leave a channel they belong to. If the user is the only owner, a newOwnerId must be provided to transfer ownership.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Successfully left the channel"),
            @ApiResponse(responseCode = "400", description = "Cannot leave the default channel, or user is the only owner without providing a new owner"),
            @ApiResponse(responseCode = "404", description = "Channel not found or user is not a member")
    })
    public ResponseEntity<Void> leave(
            @Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
            @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
            @Parameter(in = ParameterIn.HEADER, description = "Authenticated user identifier", required = true)
            @RequestHeader("X-User-Id") UUID userId,
            @Parameter(in = ParameterIn.PATH, description = "Channel identifier", required = true)
            @PathVariable UUID channelId,
            @RequestBody(required = false) LeaveChannelRequestDto request) {
        leaveChannelCommand.execute(new LeaveChannelInput(workspaceId, channelId, userId, request));
        return ResponseEntity.noContent().build();
    }
}
