package com.ticks.message.service;

import com.ticks.message.dto.response.ChannelMemberResponseDto;
import com.ticks.message.dto.response.ChannelResponseDto;
import com.ticks.message.dto.transfer.ChannelDto;
import com.ticks.message.constants.ConversationRoleEnum;
import com.ticks.message.exception.ConflictException;
import com.ticks.message.exception.NotFoundException;

import java.util.List;
import java.util.UUID;

public interface ChannelService {

    /**
     * Retrieves a channel by workspace and channel ID.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @return the channel DTO
     * @throws NotFoundException if the channel does not exist or is deleted
     */
    ChannelDto get(UUID workspaceId, UUID channelId);

    /**
     * Retrieves all non-deleted channels in a workspace.
     *
     * @param workspaceId the workspace UUID
     * @return list of channel DTOs
     */
    List<ChannelDto> getAll(UUID workspaceId);

    /**
     * Retrieves a channel visible to the given user. Public channels are
     * visible to anyone. Private channels are only visible to members.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @param userId      the user UUID
     * @return the channel DTO with the favorite flag set
     * @throws NotFoundException if the channel does not exist or is not
     *                           visible to the user
     */
    ChannelDto getVisible(UUID workspaceId, UUID channelId, UUID userId);

    /**
     * Retrieves all channels visible to the given user in a workspace.
     * Results are sorted with favorited channels first.
     *
     * @param workspaceId the workspace UUID
     * @param userId      the user UUID
     * @return list of visible channel DTOs with favorite flags
     */
    List<ChannelDto> getAllVisible(UUID workspaceId, UUID userId);

    /**
     * Creates a new channel. The channel name must be unique within the
     * workspace. If {@code memberUserIds} is provided, those users are
     * added as members.
     *
     * @param dto the channel data
     * @return the created channel DTO
     * @throws ConflictException if a channel with the same name already
     *                           exists in the workspace
     */
    ChannelDto create(ChannelDto dto);

    /**
     * Updates an existing channel's name, description, and type.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @param dto         the updated channel data
     * @return the updated channel DTO
     * @throws NotFoundException if the channel does not exist or is deleted
     * @throws ConflictException if a channel with the same name already
     *                           exists in the workspace
     */
    ChannelDto update(UUID workspaceId, UUID channelId, ChannelDto dto);

    /**
     * Soft-deletes a channel and all its messages.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @throws NotFoundException if the channel does not exist or is deleted
     */
    void delete(UUID workspaceId, UUID channelId);

    /**
     * Retrieves a channel with its member user IDs populated.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @return the channel DTO with member data
     * @throws NotFoundException if the channel does not exist or is deleted
     */
    ChannelDto getChannelWithMembersData(UUID workspaceId, UUID channelId);

    /**
     * Retrieves the members of a channel. For private channels, access is
     * restricted to channel members only.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @param userId      the requesting user UUID
     * @return list of channel member DTOs
     * @throws NotFoundException if the channel does not exist, or if the
     *                           user does not have access to a private channel
     */
    List<ChannelMemberResponseDto> getChannelMembers(UUID workspaceId, UUID channelId, UUID userId);

    /**
     * Adds a user as a member of a channel.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @param userId      the user UUID to add
     * @return the channel response DTO
     * @throws NotFoundException if the channel does not exist or is deleted
     */
    ChannelResponseDto addChannelMember(UUID workspaceId, UUID channelId, UUID userId);

    /**
     * Removes a user from a channel's membership.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @param userId      the user UUID to remove
     * @throws NotFoundException if the channel or the membership does not exist
     */
    void removeChannelMember(UUID workspaceId, UUID channelId, UUID userId);

    /**
     * Sets or unsets the favorite flag for a channel member.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @param userId      the user UUID
     * @param favorite    the favorite flag value
     * @throws NotFoundException if the channel or the membership does not exist
     */
    void setFavorite(UUID workspaceId, UUID channelId, UUID userId, boolean favorite);

    /**
     * Retrieves the role of a user in a channel.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @param userId      the user UUID
     * @return the member's channel role
     * @throws NotFoundException if the channel does not exist or the user is
     *                           not a member
     */
    ConversationRoleEnum getMemberChannelRole(UUID workspaceId, UUID channelId, UUID userId);

    /**
     * Updates the role of a channel member.
     *
     * @param workspaceId  the workspace UUID
     * @param channelId    the channel UUID
     * @param targetUserId the target user UUID
     * @param newRole      the new channel role
     * @return the updated member DTO
     * @throws NotFoundException if the channel or the target member does not
     *                           exist
     */
    ChannelMemberResponseDto updateMemberRole(UUID workspaceId, UUID channelId, UUID targetUserId, ConversationRoleEnum newRole);

    /**
     * Counts the number of {@code OWNER} role members in a channel.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     * @return the number of channel owners
     * @throws NotFoundException if the channel does not exist or is deleted
     */
    long countChannelOwners(UUID workspaceId, UUID channelId);

    /**
     * Checks whether a workspace role has edit permissions.
     *
     * @param workspaceRole the workspace role string (OWNER, ADMIN, MEMBER, GUEST)
     * @return true if the role is OWNER or ADMIN, false otherwise
     */
    boolean canEditWorkspace(String workspaceRole);

    /**
     * Fetches the workspace-level role for a user via workspace-service.
     *
     * @param workspaceId the workspace UUID
     * @param userId      the user UUID
     * @return the workspace role string (OWNER, ADMIN, MEMBER, GUEST)
     */
    String getWorkspaceMemberRole(UUID workspaceId, UUID userId);

    /**
     * Verifies that the user is a member of the workspace. Throws
     * {@link com.ticks.message.exception.ForbiddenException} if not.
     *
     * @param workspaceId the workspace UUID
     * @param userId      the user UUID
     * @throws com.ticks.message.exception.ForbiddenException if the user is
     *                                                         not a workspace member
     */
    void ensureWorkspaceMember(UUID workspaceId, UUID userId);

    /**
     * Automatically joins a user to all public channels in a workspace.
     *
     * @param workspaceId the workspace UUID
     * @param userId      the user UUID to join
     */
    void autoJoinPublicChannels(UUID workspaceId, UUID userId);

    /**
     * Automatically joins all workspace members to a newly created public channel.
     *
     * @param workspaceId the workspace UUID
     * @param channelId   the channel UUID
     */
    void autoJoinMembersToPublicChannel(UUID workspaceId, UUID channelId);

    /**
     * Checks if the workspace has a "general" channel.
     *
     * @param workspaceId the workspace UUID
     * @return true if general channel exists, false otherwise
     */
    boolean hasGeneralChannel(UUID workspaceId);
}
