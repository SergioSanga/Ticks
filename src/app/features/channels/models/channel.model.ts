export type ChannelVisibility = 'PUBLIC' | 'PRIVATE';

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
  readonly createdAt: string;
  readonly updatedAt: string;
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
