export type WorkspaceRole = 'OWNER' | 'ADMIN' | 'MEMBER';

export interface Workspace {
  id: string;
  name: string;
  slug?: string;
  description?: string;
  icon?: string;
  inviteCode?: string;
  memberCount?: number;
  ownerId: string;
  role?: WorkspaceRole;
  createdAt: Date;
  updatedAt: Date;
}

export interface UpdateWorkspaceRequest {
  name?: string;
  icon?: string;
}

export interface WorkspaceInvite {
  id: string;
  name: string;
  icon?: string;
  memberCount: number;
}

export interface Channel {
  id: string;
  workspaceId: string;
  name: string;
  description?: string;
  isPrivate: boolean;
  createdAt: Date;
  updatedAt: Date;
}

export interface Message {
  id: string;
  channelId: string;
  userId: string;
  content: string;
  attachments?: Attachment[];
  createdAt: Date;
  updatedAt: Date;
  editedAt?: Date;
}

export interface Attachment {
  id: string;
  name: string;
  url: string;
  type: string;
  size: number;
}
