import { AvatarColor } from '../../workspace/models/chat-view.model';
import { ChatAttachment, ChatAuthor, ChatDateGroup, ChatMessage } from '../models/chat-view.model';
import { MessageFileResponseDto, MessageResponseDto } from '../models/message-dto.model';

export interface MemberIdentity {
  readonly name: string;
  readonly initials: string;
  readonly username?: string;
  readonly roleName?: string;
}

const COLORS: readonly AvatarColor[] = [
  AvatarColor.Blurple,
  AvatarColor.Green,
  AvatarColor.Amber,
  AvatarColor.Red,
];

const DEFAULT_AUTHOR: MemberIdentity = { name: 'Usuario', initials: 'U' };

const identityFromId = (id: string | undefined): MemberIdentity => {
  if (!id) {
    return DEFAULT_AUTHOR;
  }
  return { name: `Usuario ${id.slice(0, 4)}`, initials: 'U' };
};

export const toAuthorIdentity = (
  userId: string,
  currentUserId: string | null,
  members: ReadonlyMap<string, MemberIdentity>
): MemberIdentity => {
  const member = members.get(userId);
  if (member) {
    return member;
  }
  if (currentUserId && userId === currentUserId) {
    return { name: 'Tú', initials: 'TU' };
  }
  return identityFromId(userId);
};

const colorFor = (userId: string): AvatarColor => {
  let hash = 0;
  for (let i = 0; i < userId.length; i += 1) {
    hash = (hash * 31 + userId.charCodeAt(i)) | 0;
  }
  return COLORS[Math.abs(hash) % COLORS.length];
};

const toAttachment = (file: MessageFileResponseDto): ChatAttachment => ({
  fileItemId: file.fileItemId,
  fileName: file.fileName,
  mimeType: file.mimeType ?? null,
  fileSize: file.fileSize ?? null,
  isImage: (file.mimeType ?? '').startsWith('image/'),
});

export const toChatMessage = (
  dto: MessageResponseDto,
  author: MemberIdentity,
  accentSeed: string
): ChatMessage => ({
  id: dto.id,
  conversationId: dto.conversationId,
  workspaceId: dto.workspaceId,
  author: {
    name: author.name,
    initials: author.initials,
    color: colorFor(accentSeed),
    userId: dto.userId,
    username: author.username,
    roleName: author.roleName,
  } as ChatAuthor,
  time: formatTime(dto.createdAt),
  createdAt: dto.createdAt,
  body: dto.content,
  edited: dto.edited,
  pinned: dto.pinned,
  threadCount: dto.replyCount > 0 ? dto.replyCount : undefined,
  parentId: dto.parentId ?? null,
  grouped: false,
  isFollowing: dto.following,
  reactions: dto.reactions?.map(r => ({ emoji: r.emoji, count: r.count, reacted: r.reacted })),
  attachments: dto.files?.length ? dto.files.map(toAttachment) : undefined,
});

export type MessageFlat = ChatMessage & { readonly createdAt: string };

export const toFlatMessages = (
  dtos: readonly MessageResponseDto[],
  currentUserId: string | null,
  members: ReadonlyMap<string, MemberIdentity>,
  accentSeeds: ReadonlyMap<string, string>
): MessageFlat[] =>
  dtos
    .filter(dto => !dto.contentDeleted)
    .map(dto => {
      const seed = accentSeeds.get(dto.userId) ?? dto.userId;
      const author = toAuthorIdentity(dto.userId, currentUserId, members);
      return { ...toChatMessage(dto, author, seed), createdAt: dto.createdAt };
    });

export const groupByDate = (messages: readonly MessageFlat[]): ChatDateGroup[] => {
  const byDay = new Map<string, { label: string; messages: MessageFlat[] }>();

  for (const message of messages) {
    const day = new Date(message.createdAt);
    const key = day.toDateString();
    const existing = byDay.get(key);
    const label = day.toLocaleDateString(undefined, {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
    });

    if (existing) {
      existing.messages.push(message);
    } else {
      byDay.set(key, {
        label: label.charAt(0).toUpperCase() + label.slice(1),
        messages: [message],
      });
    }
  }

  return Array.from(byDay.values()).map(group => ({
    id: group.label,
    label: group.label,
    messages: group.messages,
  }));
};

export const formatTime = (iso: string): string =>
  new Date(iso).toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' });

export const formatFullTimestamp = (iso: string): string => {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  return date.toLocaleString(undefined, {
    weekday: 'long',
    year: 'numeric',
    month: 'long',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
};

export type RealtimeMessageType =
  | 'MESSAGE_CREATED'
  | 'MESSAGE_UPDATED'
  | 'MESSAGE_DELETED'
  | 'MESSAGE_PINNED'
  | 'MESSAGE_UNPINNED'
  | 'REACTION_ADDED'
  | 'REACTION_REMOVED'
  | 'USER_TYPING'
  | 'USER_STOPPED_TYPING'
  | 'CONVERSATION_READ';

export interface TypingPayload {
  readonly userId: string;
}

export interface ConversationReadPayload {
  readonly userId: string;
  readonly readAt: string;
}

export interface ReactionPayload {
  readonly messageId: string;
  readonly emoji: string;
  readonly userId: string;
  readonly count: number;
}

export interface RealtimeMessageEvent {
  readonly type: RealtimeMessageType;
  readonly workspaceId: string;
  readonly conversationId: string;
  readonly payload: MessageResponseDto | TypingPayload | ReactionPayload | ConversationReadPayload;
  readonly occurredAt: string;
}

export const toFlatMessage = (
  dto: MessageResponseDto,
  currentUserId: string | null,
  members: ReadonlyMap<string, MemberIdentity>
): MessageFlat => toFlatMessages([dto], currentUserId, members, new Map())[0];
