import { AvatarColor } from '../../workspace/models/chat-view.model';

export enum NotificationType {
  Mention = 'mention',
  Reaction = 'reaction',
  Reply = 'reply',
  Task = 'task',
  TaskUpdate = 'task_update',
  Dm = 'dm',
  ChannelInvite = 'channel_invite',
}

export enum NotificationFilter {
  All = 'all',
  Unread = 'unread',
  Mentions = 'mentions',
  Tasks = 'tasks',
}

export enum NotificationGroup {
  Today = 'today',
  Yesterday = 'yesterday',
  ThisWeek = 'thisWeek',
}

export interface NotificationUser {
  readonly name: string;
  readonly initials: string;
  readonly color: AvatarColor;
}

export interface Notification {
  readonly id: string;
  readonly type: NotificationType;
  readonly user: NotificationUser;
  readonly channel?: string;
  readonly preview?: string;
  readonly message?: string;
  readonly emoji?: string;
  readonly task?: string;
  readonly action?: string;
  readonly status?: string;
  readonly createdAt: string;
  readonly read: boolean;
}

export interface NotificationGroupData {
  readonly label: string;
  readonly id: NotificationGroup;
  readonly items: readonly Notification[];
}

export interface NotificationCounts {
  readonly all: number;
  readonly unread: number;
  readonly mentions: number;
  readonly tasks: number;
}

export type BackendNotificationType = 'MESSAGE' | 'MENTION' | 'TASK' | 'EVENT' | 'DM' | 'REACTION';

export interface BackendNotificationDto {
  readonly id: string;
  readonly type: BackendNotificationType;
  readonly title: string;
  readonly message: string;
  readonly linkType?: 'CHANNEL' | 'TASK' | 'USER' | 'WORKSPACE';
  readonly linkId?: string;
  readonly read: boolean;
  readonly createdAt: string;
  readonly actorUserId: string;
  readonly workspaceId: string;
}

const AVATAR_COLORS: readonly AvatarColor[] = [
  AvatarColor.Blurple,
  AvatarColor.Green,
  AvatarColor.Amber,
  AvatarColor.Red,
];

export const DEFAULT_USER_LABEL = 'Usuario';

export const GROUP_LABELS = {
  Today: 'Hoy',
  Yesterday: 'Ayer',
  ThisWeek: 'Esta semana',
} as const;

export function avatarColorFromInitials(initials: string): AvatarColor {
  let hash = 0;
  for (let i = 0; i < initials.length; i++) {
    hash = initials.charCodeAt(i) + ((hash << 5) - hash);
  }
  return AVATAR_COLORS[Math.abs(hash) % AVATAR_COLORS.length];
}

export function mapBackendNotification(dto: BackendNotificationDto): Notification {
  const type = mapBackendType(dto.type);
  const user: NotificationUser = {
    name: dto.title.split(' ')[0] ?? DEFAULT_USER_LABEL,
    initials: dto.title.charAt(0).toUpperCase(),
    color: avatarColorFromInitials(dto.title.charAt(0).toUpperCase()),
  };
  return {
    id: dto.id,
    type,
    user,
    channel: dto.linkType === 'CHANNEL' ? dto.linkId : undefined,
    preview: dto.type === 'MENTION' || dto.type === 'DM' ? dto.message : undefined,
    message: dto.type === 'REACTION' ? dto.message : undefined,
    emoji: dto.type === 'REACTION' ? extractEmoji(dto.message) : undefined,
    task: dto.type === 'TASK' || dto.type === 'EVENT' ? dto.title : undefined,
    createdAt: dto.createdAt,
    read: dto.read,
  };
}

function mapBackendType(type: BackendNotificationType): NotificationType {
  switch (type) {
    case 'MENTION':
      return NotificationType.Mention;
    case 'REACTION':
      return NotificationType.Reaction;
    case 'DM':
      return NotificationType.Dm;
    case 'TASK':
      return NotificationType.Task;
    case 'EVENT':
      return NotificationType.ChannelInvite;
    case 'MESSAGE':
      return NotificationType.Reply;
    default:
      return NotificationType.Mention;
  }
}

function extractEmoji(message: string): string | undefined {
  const emojiRegex = /[\p{Extended_Pictographic}]/u;
  const match = message.match(emojiRegex);
  return match ? match[0] : undefined;
}
