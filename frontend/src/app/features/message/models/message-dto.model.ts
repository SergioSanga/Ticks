export enum MessageType {
  Text = 'TEXT',
  Image = 'IMAGE',
  File = 'FILE',
  Audio = 'AUDIO',
  Video = 'VIDEO',
  System = 'SYSTEM',
}

export interface MessageFileResponseDto {
  readonly fileItemId: string;
  readonly fileName: string;
  readonly mimeType: string;
  readonly fileSize: number;
  readonly orderIndex: number;
}

export interface ConversationFileDto {
  readonly fileItemId: string;
  readonly fileName: string;
  readonly mimeType: string | null;
  readonly fileSize: number | null;
  readonly messageId: string;
  readonly userId: string;
  readonly sharedAt: string;
}

export interface ReactionAggregateDto {
  readonly emoji: string;
  readonly count: number;
  readonly reacted: boolean;
}

export interface MessageResponseDto {
  readonly id: string;
  readonly conversationId: string;
  readonly workspaceId: string;
  readonly userId: string;
  readonly parentId: string | null;
  readonly content: string;
  readonly messageType: MessageType;
  readonly edited: boolean;
  readonly pinned: boolean;
  readonly contentDeleted: boolean;
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly replyCount: number;
  readonly files: MessageFileResponseDto[];
  readonly following?: boolean;
  readonly reactions?: readonly ReactionAggregateDto[];
}

export interface CreateMessageRequest {
  readonly content: string;
  readonly messageType?: MessageType;
  readonly fileItemIds?: readonly string[];
}

export interface UpdateMessageRequest {
  readonly content: string;
}

export interface ConversationResponseDto {
  readonly id: string;
  readonly workspaceId: string;
  readonly participantIds: readonly string[];
  readonly createdAt: string;
  readonly updatedAt: string;
  readonly pinned: boolean;
}

export interface BlockStatusDto {
  readonly blocked: boolean;
}

export interface WorkspaceMemberDto {
  readonly id: string;
  readonly userId: string;
  readonly username: string;
  readonly name: string;
  readonly roleName: string;
  readonly createdAt: string;
  readonly isActive: boolean;
}
export interface PinnedMessagesResponseDto {
  readonly messages: readonly MessageResponseDto[];
  readonly totalCount: number;
  readonly hasMore: boolean;
  readonly canManage: boolean;
}

export interface UnreadState {
  readonly conversationId: string;
  readonly unreadCount: number;
  readonly firstUnreadMessageId: string | null;
}

export type SummaryMode = 'BASIC' | 'ADVANCED';

export interface ConversationUnreadCount {
  readonly conversationId: string;
  readonly unreadCount: number;
}

export interface MemberReadState {
  readonly userId: string;
  readonly lastReadAt: string | null;
}

export interface ConversationReadState {
  readonly conversationId: string;
  readonly members: readonly MemberReadState[];
}

export interface UnreadSummary {
  readonly conversationId: string;
  readonly unreadCount: number;
  readonly summarizedCount: number;
  readonly firstUnreadMessageId: string | null;
  readonly summary: string;
}
