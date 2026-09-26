import { UserStatus } from '../../../models';
import { FileTone, MediaKind } from '../../../utils';
import { Resource } from '../../../shared/components/resource-card/resource-card.model';
import { AvatarColor, MemberAvatar } from '../../workspace/models/chat-view.model';

export interface ChannelListItem {
  readonly id: string;
  readonly name: string;
  readonly isPrivate: boolean;
  readonly unreadCount?: number;
  readonly muted?: boolean;
}

export interface ChannelSection {
  readonly title: string;
  readonly channels: readonly ChannelListItem[];
}

export interface DirectMessageItem {
  readonly id: string;
  readonly name: string;
  readonly initials: string;
  readonly color: AvatarColor;
  readonly status: UserStatus;
  readonly unreadCount?: number;
  readonly pinned?: boolean;
}

export interface ChannelHeader {
  readonly name: string;
  readonly description: string;
  readonly memberCount: number;
  readonly isPrivate: boolean;
  readonly members: readonly MemberAvatar[];
}

export interface ChatAuthor {
  readonly name: string;
  readonly initials: string;
  readonly color: AvatarColor;
  readonly status?: UserStatus;
  readonly userId?: string;
  readonly username?: string;
  readonly roleName?: string;
}

export interface ChatReaction {
  readonly emoji: string;
  readonly count: number;
  readonly reacted: boolean;
}

export interface ChatAttachment {
  readonly fileItemId: string;
  readonly fileName: string;
  readonly mimeType: string | null;
  readonly fileSize: number | null;
  readonly isImage: boolean;
}

export type AttachmentVariant = 'inline' | 'grid' | 'list';

export interface AttachmentRow {
  readonly id: string;
  readonly url: string | null;
  readonly resource: Resource;
}

export interface AttachmentTile {
  readonly id: string;
  readonly url: string | null;
  readonly failed: boolean;
  readonly kind: MediaKind;
  readonly name: string;
  readonly size: string;
  readonly extension: string;
  readonly tone: FileTone;
}

export type MessageSendState = 'sending' | 'failed';

export type MessageReceipt = 'sending' | 'failed' | 'sent' | 'read';

export interface ChatMessage {
  readonly id: string;
  readonly conversationId?: string;
  readonly workspaceId?: string;
  readonly author: ChatAuthor;
  readonly time: string;
  readonly body: string;
  readonly createdAt?: string;
  readonly edited?: boolean;
  readonly pinned?: boolean;
  readonly grouped?: boolean;
  readonly reactions?: readonly ChatReaction[];
  readonly threadCount?: number;
  readonly parentId?: string | null;
  readonly isFollowing?: boolean;
  readonly attachments?: readonly ChatAttachment[];
  readonly sendState?: MessageSendState;
}

export interface ChatDateGroup {
  readonly id: string;
  readonly label: string;
  readonly messages: readonly ChatMessage[];
}

export enum ChatHeaderAction {
  Pins = 'pins',
  Tasks = 'tasks',
  Search = 'search',
  Info = 'info',
  Members = 'members',
  More = 'more',
  Profile = 'profile',
  Settings = 'settings',
  JumpToDate = 'jumpToDate',
  Summarize = 'summarize',
}

export interface ChatHeaderActionItem {
  readonly id: ChatHeaderAction;
  readonly icon: string;
  readonly label: string;
  readonly badge?: number;
}

export enum MessageAction {
  Pin = 'pin',
  React = 'react',
  Thread = 'thread',
  Edit = 'edit',
  Task = 'task',
  Delete = 'delete',
}

export enum MessageSegmentKind {
  Link = 'link',
  Text = 'text',
  Mention = 'mention',
  Bold = 'bold',
  Italic = 'italic',
  Strike = 'strike',
  Code = 'code',
}

export interface MessageSegment {
  readonly kind: MessageSegmentKind;
  readonly value: string;
}
