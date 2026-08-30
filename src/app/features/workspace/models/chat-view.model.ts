import { UserStatus } from '../../../models';

export enum AvatarColor {
  Blurple = 'blurple',
  Green = 'green',
  Amber = 'amber',
  Red = 'red',
}

export enum RailDestination {
  Workspaces = 'workspaces',
  DirectMessages = 'direct-messages',
  Channels = 'channels',
  Tasks = 'tasks',
  Members = 'members',
  Files = 'files',
  Notifications = 'notifications',
  Calendar = 'calendar',
}

export interface RailItem {
  readonly id: RailDestination;
  readonly icon: string;
  readonly label: string;
  readonly badge?: number;
  readonly route: string;
}

export interface WorkspaceSummary {
  readonly name: string;
  readonly initial: string;
  readonly memberCount: number;
}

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
}

export interface ChannelHeader {
  readonly name: string;
  readonly description: string;
  readonly memberCount: number;
  readonly isPrivate: boolean;
  readonly members: readonly MemberAvatar[];
}

export interface MemberAvatar {
  readonly initials: string;
  readonly color: AvatarColor;
}

export interface ChatAuthor {
  readonly name: string;
  readonly initials: string;
  readonly color: AvatarColor;
  readonly status?: UserStatus;
}

export interface ChatReaction {
  readonly emoji: string;
  readonly count: number;
  readonly reacted: boolean;
}

export interface ChatMessage {
  readonly id: string;
  readonly author: ChatAuthor;
  readonly time: string;
  readonly body: string;
  readonly edited?: boolean;
  readonly grouped?: boolean;
  readonly reactions?: readonly ChatReaction[];
  readonly threadCount?: number;
}

export interface ChatDateGroup {
  readonly id: string;
  readonly label: string;
  readonly messages: readonly ChatMessage[];
}

export enum ChatHeaderAction {
  Call = 'call',
  Video = 'video',
  Pins = 'pins',
  Tasks = 'tasks',
  Search = 'search',
  Info = 'info',
  More = 'more',
  Profile = 'profile',
  Settings = 'settings',
}

export interface ChatHeaderActionItem {
  readonly id: ChatHeaderAction;
  readonly icon: string;
  readonly label: string;
  readonly badge?: number;
}

export enum MessageSegmentKind {
  Text = 'text',
  Mention = 'mention',
  Bold = 'bold',
}

export interface MessageSegment {
  readonly kind: MessageSegmentKind;
  readonly value: string;
}
