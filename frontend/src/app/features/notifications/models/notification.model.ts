import { AvatarColor } from '../../workspace/models/chat-view.model';

export enum NotificationType {
  Pinned = 'pinned',
  Mention = 'mention',
  Reaction = 'reaction',
  Reply = 'reply',
  Task = 'task',
  TaskUpdate = 'task_update',
  Dm = 'dm',
  ChannelInvite = 'channel_invite',
  Profile = 'profile',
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
  Older = 'older',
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
  readonly actorUserId?: string;
  readonly workspaceId?: string;
  readonly channel?: string;
  readonly linkType?: BackendLinkType;
  readonly linkId?: string;
  readonly conversationId?: string;
  readonly threadId?: string;
  readonly replyId?: string;
  readonly threadPreview?: string;
  readonly replyPreview?: string;
  readonly conversationName?: string;
  readonly title: string;
  readonly titleKey?: string;
  readonly message?: string;
  readonly createdAt: string;
  readonly read: boolean;
}

export interface NotificationCluster {
  readonly key: string;
  readonly items: readonly Notification[];
  readonly unreadCount: number;
}

export interface NotificationGroupData {
  readonly label: string;
  readonly id: NotificationGroup;
  readonly items: readonly Notification[];
  readonly clusters: readonly NotificationCluster[];
}

export interface NotificationCounts {
  readonly all: number;
  readonly unread: number;
  readonly mentions: number;
  readonly tasks: number;
}

export type BackendNotificationType =
  | 'MESSAGE'
  | 'MENTION'
  | 'TASK'
  | 'EVENT'
  | 'DM'
  | 'REACTION'
  | 'PROFILE';

export type BackendLinkType = 'MESSAGE' | 'TASK' | 'EVENT' | 'CHANNEL';

export interface BackendNotificationDto {
  readonly id: string;
  readonly userId: string;
  readonly workspaceId?: string | null;
  readonly type: BackendNotificationType;
  readonly title: string;
  readonly message?: string | null;
  readonly titleKey?: string | null;
  readonly linkType?: BackendLinkType | null;
  readonly linkId?: string | null;
  readonly conversationId?: string | null;
  readonly actorUserId?: string | null;
  readonly threadId?: string | null;
  readonly replyId?: string | null;
  readonly threadPreview?: string | null;
  readonly replyPreview?: string | null;
  readonly conversationName?: string | null;
  readonly read: boolean;
  readonly readAt?: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface NotificationPage {
  readonly content: readonly BackendNotificationDto[];
  readonly totalElements: number;
  readonly totalPages: number;
  readonly number: number;
  readonly size: number;
  readonly last: boolean;
}

const AVATAR_COLORS: readonly AvatarColor[] = [
  AvatarColor.Blurple,
  AvatarColor.Green,
  AvatarColor.Amber,
  AvatarColor.Red,
];

export const DEFAULT_USER_LABEL = 'Usuario';

export const SYSTEM_NOTIFICATION_TITLE_KEYS: ReadonlySet<string> = new Set([
  'notification.welcome.title',
  'notification.workspaceJoined.title',
  'notification.workspaceRemoved.title',
  'notification.profileUpdated.title',
  'notification.accountDeleted.title',
]);

export function isSystemNotification(notification: Pick<Notification, 'titleKey'>): boolean {
  return Boolean(
    notification.titleKey && SYSTEM_NOTIFICATION_TITLE_KEYS.has(notification.titleKey)
  );
}

export const GROUP_LABELS = {
  Today: 'Hoy',
  Yesterday: 'Ayer',
  ThisWeek: 'Esta semana',
  Older: 'Anteriores',
} as const;

export function avatarColorFromInitials(initials: string): AvatarColor {
  let hash = 0;
  for (let i = 0; i < initials.length; i++) {
    hash = initials.charCodeAt(i) + ((hash << 5) - hash);
  }
  return AVATAR_COLORS[Math.abs(hash) % AVATAR_COLORS.length];
}

export function mapBackendNotification(dto: BackendNotificationDto): Notification {
  const type =
    dto.titleKey === 'notification.messagePinned.title'
      ? NotificationType.Pinned
      : mapBackendType(dto.type);
  const fallbackName = dto.actorUserId ? DEFAULT_USER_LABEL : dto.title.split(' ')[0];
  const name = fallbackName || DEFAULT_USER_LABEL;
  const initials = name.charAt(0).toUpperCase();
  const user: NotificationUser = {
    name,
    initials,
    color: avatarColorFromInitials(initials),
  };
  return {
    id: dto.id,
    type,
    user,
    actorUserId: dto.actorUserId ?? undefined,
    workspaceId: dto.workspaceId ?? undefined,
    channel:
      dto.linkType === 'CHANNEL'
        ? ((dto.threadId ? dto.conversationId : dto.linkId) ?? undefined)
        : undefined,
    linkType: dto.linkType ?? undefined,
    linkId: dto.linkId ?? undefined,
    conversationId: dto.conversationId ?? undefined,
    threadId: dto.threadId ?? undefined,
    replyId: dto.replyId ?? undefined,
    threadPreview: dto.threadPreview ?? undefined,
    replyPreview: dto.replyPreview ?? undefined,
    conversationName: dto.conversationName ?? undefined,
    title: dto.title,
    titleKey: dto.titleKey ?? undefined,
    message: dto.message ?? undefined,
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
    case 'PROFILE':
      return NotificationType.Profile;
    default:
      return NotificationType.Mention;
  }
}
