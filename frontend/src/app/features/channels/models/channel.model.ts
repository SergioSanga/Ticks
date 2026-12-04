import { ConversationFileDto } from '../../message/models/message-dto.model';

export type ChannelVisibility = 'PUBLIC' | 'PRIVATE';

export enum ChannelDetailsTab {
  About = 'about',
  Members = 'members',
  Files = 'files',
  Media = 'media',
}

export interface ChannelDetailsTabItem {
  readonly id: ChannelDetailsTab;
  readonly label: string;
}

export interface ChannelFilesState {
  readonly loading: boolean;
  readonly error: string | null;
  readonly files: readonly ConversationFileDto[];
}

export interface ChannelMember {
  readonly userId: string;
  readonly role: string;
  readonly joinedAt: string;
}

export interface Channel {
  readonly id: string;
  readonly name: string;
  readonly description: string;
  readonly memberCount: number;
  readonly isPrivate: boolean;
  readonly isFavorite: boolean;
  readonly isJoined: boolean;
  readonly createdBy: string;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface ChannelResponseDto {
  readonly id: string;
  readonly name: string;
  readonly description: string;
  readonly visibility: ChannelVisibility;
  readonly createdBy: string;
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly favorite?: boolean;
}

export type RealtimeWorkspaceType = 'CHANNEL_CREATED';

export interface RealtimeWorkspaceEvent {
  readonly type: RealtimeWorkspaceType;
  readonly workspaceId: string;
  readonly conversationId: string;
  readonly payload: ChannelResponseDto;
  readonly occurredAt: string;
}

export interface ChannelMemberDetail {
  readonly userId: string;
  readonly name: string;
  readonly username: string;
  readonly role: string;
  readonly joinedAt: string;
  readonly isActive: boolean;
  readonly initials: string;
  readonly color: string;
}

export interface CreateChannelRequest {
  readonly name: string;
  readonly description?: string;
  readonly visibility: ChannelVisibility;
}

export interface UpdateChannelRequest {
  readonly name?: string;
  readonly description?: string;
  readonly visibility: ChannelVisibility;
}

export type ChannelFilter = 'all' | 'favorites' | 'joined' | 'public' | 'private';

export interface AddMembersRequest {
  readonly memberIds: readonly string[];
}
