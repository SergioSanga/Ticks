import { computed, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { AuthStore } from '../../auth/store/auth.store';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { ChannelsService } from '../../channels/services/channels.service';
import {
  Channel,
  ChannelMember,
  RealtimeWorkspaceEvent,
} from '../../channels/models/channel.model';
import { MessageService } from '../services/message.service';
import {
  ChatDateGroup,
  ChatMessage,
  ChannelHeader,
  DirectMessageItem,
  MessageSendState,
} from '../models/chat-view.model';
import {
  ConversationResponseDto,
  MessageResponseDto,
  ReactionAggregateDto,
  UnreadState,
  UnreadSummary,
  SummaryMode,
  MessageType,
  WorkspaceMemberDto,
} from '../models/message-dto.model';
import { UserStatus } from '../../../models';
import { MemberAvatar } from '../../workspace/models/chat-view.model';
import {
  ConversationReadPayload,
  MemberIdentity,
  ReactionPayload,
  RealtimeMessageEvent,
  TypingPayload,
  groupByDate,
  toFlatMessage,
  toFlatMessages,
} from '../utils/message.mapper';
import { TextUtils, assignColor } from '../../../utils';
import { WebSocketService } from '../../../core/services/websocket.service';
import {
  conversationTopic,
  typingStartTopic,
  typingStopTopic,
  workspaceTopic,
} from '../../../core/constants';
import { NotificationSoundService } from '../../notifications/services/notification-sound.service';
import { getAccessToken } from '../../../core/auth-storage';

const FALLBACK_MESSAGE_ERROR = 'Ocurrió un error inesperado.';

const localIsoNow = (): string => {
  const now = new Date();
  return new Date(now.getTime() - now.getTimezoneOffset() * 60_000).toISOString().slice(0, -1);
};
const FALLBACK_SUMMARY_ERROR = 'No se pudo generar el resumen en este momento.';
const TYPING_TIMEOUT_MS = 3000;
const MIN_UNREAD_FOR_SUMMARY = 2;
const MESSAGE_PAGE_SIZE = 50;
const HISTORY_FUTURE_CURSOR = '9999-12-31T23:59:59';
const MAX_NEWER_ITERATIONS = 10;
const MAX_HISTORY_WALK_ITERATIONS = 10;
const DATE_ONLY_PATTERN = /^\d{4}-\d{2}-\d{2}$/;
const inFlightReactions = new Set<string>();
let markReadInFlight = false;
let viewingLatest = true;

const toSummaryError = (error: unknown): string => {
  if (error instanceof HttpErrorResponse) {
    const message = error.error?.message;
    return typeof message === 'string' && message.trim().length > 0
      ? message
      : FALLBACK_SUMMARY_ERROR;
  }
  if (error instanceof Error && error.message.trim().length > 0) {
    return error.message;
  }
  return FALLBACK_SUMMARY_ERROR;
};

const toMessageError = (error: unknown): string => {
  if (error instanceof HttpErrorResponse) {
    return error.error?.message ?? error.message ?? FALLBACK_MESSAGE_ERROR;
  }
  if (error instanceof Error) {
    return error.message || FALLBACK_MESSAGE_ERROR;
  }
  return typeof error === 'string' && error.trim().length > 0 ? error : FALLBACK_MESSAGE_ERROR;
};

const resolveFollowing = (value: unknown, fallback: boolean): boolean => {
  if (typeof value === 'boolean') {
    return value;
  }
  if (
    value !== null &&
    typeof value === 'object' &&
    'following' in (value as Record<string, unknown>)
  ) {
    return Boolean((value as { following: boolean }).following);
  }
  return fallback;
};

type StoredMessage = ChatMessage & { readonly createdAt: string };

export interface MessageState {
  readonly channels: Channel[];
  readonly directMessages: DirectMessageItem[];
  readonly directChannels: Channel[];
  readonly activeChannel: Channel | null;
  readonly messages: StoredMessage[];
  readonly channelMembers: MemberAvatar[];
  readonly threadRoot: ChatMessage | null;
  readonly threadReplies: ChatMessage[];
  readonly highlightedReplyId: string | null;
  readonly threadIsFollowing: boolean | null;
  readonly isFollowLoading: boolean;
  readonly isLoading: boolean;
  readonly isReactionLoading: boolean;
  readonly error: string | null;
  readonly blockedUserIds: readonly string[];
  readonly isBlockActionLoading: boolean;
  readonly workspaceMembers: WorkspaceMemberDto[];
  readonly typingNames: string[];
  readonly pinnedMessages: StoredMessage[];
  readonly pinnedCount: number;
  readonly canManagePins: boolean;
  readonly pinsLoading: boolean;
  readonly pinsError: string | null;
  readonly pinActionId: string | null;
  readonly pinsPage: number;
  readonly pinsHasMore: boolean;
  readonly pinsOpen: boolean;
  readonly unreadState: UnreadState | null;
  readonly unreadSummary: UnreadSummary | null;
  readonly unreadSummaryLoading: boolean;
  readonly unreadSummaryError: string | null;
  readonly conversationSummaryOpen: boolean;
  readonly readState: Readonly<Record<string, string | null>>;
  readonly unreadCounts: Readonly<Record<string, number>>;
  readonly isLoadingOlder: boolean;
  readonly hasMoreOlder: boolean;
  readonly isLoadingNewer: boolean;
  readonly hasMoreNewer: boolean;
}

const initialPinsState = {
  pinnedMessages: [] as StoredMessage[],
  pinnedCount: 0,
  canManagePins: false,
  pinsLoading: false,
  pinsError: null as string | null,
  pinActionId: null as string | null,
  pinsPage: 0,
  pinsHasMore: false,
  pinsOpen: false,
};

const initialUnreadState = {
  unreadState: null as UnreadState | null,
  unreadSummary: null as UnreadSummary | null,
  unreadSummaryLoading: false,
  unreadSummaryError: null as string | null,
  conversationSummaryOpen: false,
  readState: {} as Readonly<Record<string, string | null>>,
};

const initialMessageState: MessageState = {
  ...initialPinsState,
  ...initialUnreadState,
  unreadCounts: {},
  channels: [],
  directMessages: [],
  directChannels: [],
  activeChannel: null,
  messages: [],
  channelMembers: [],
  threadRoot: null,
  threadReplies: [],
  highlightedReplyId: null,
  threadIsFollowing: null,
  isFollowLoading: false,
  isLoading: false,
  isReactionLoading: false,
  error: null,
  blockedUserIds: [],
  isBlockActionLoading: false,
  workspaceMembers: [],
  typingNames: [],
  isLoadingOlder: false,
  hasMoreOlder: false,
  isLoadingNewer: false,
  hasMoreNewer: false,
};

const upsertMessage = <T extends { readonly id: string }>(list: readonly T[], message: T): T[] => {
  const index = list.findIndex(m => m.id === message.id);
  if (index === -1) {
    return [...list, message];
  }
  const next = [...list];
  next[index] = message;
  return next;
};

const removeMessage = <T extends { readonly id: string }>(
  list: readonly T[],
  messageId: string
): T[] => list.filter(m => m.id !== messageId);

const prependMessages = (
  existing: readonly StoredMessage[],
  older: readonly StoredMessage[]
): StoredMessage[] => {
  if (older.length === 0) return [...existing];
  const seen = new Set(existing.map(message => message.id));
  const fresh = older.filter(message => !seen.has(message.id));
  return fresh.length > 0 ? [...fresh, ...existing] : [...existing];
};

const mergeChronological = (
  base: readonly StoredMessage[],
  incoming: readonly StoredMessage[]
): StoredMessage[] => {
  if (incoming.length === 0) return [...base];
  const byId = new Map<string, StoredMessage>();
  base.forEach(message => byId.set(message.id, message));
  incoming.forEach(message => {
    if (!byId.has(message.id)) byId.set(message.id, message);
  });
  return Array.from(byId.values()).sort((a, b) =>
    a.createdAt < b.createdAt ? -1 : a.createdAt > b.createdAt ? 1 : 0
  );
};

const nextDayStart = (date: string): string => {
  const [year, month, day] = date.split('-').map(Number);
  const next = new Date(Date.UTC(year, month - 1, day + 1));
  const pad = (value: number): string => String(value).padStart(2, '0');
  return `${next.getUTCFullYear()}-${pad(next.getUTCMonth() + 1)}-${pad(next.getUTCDate())}T00:00:00`;
};

const patchReaction = (
  reactions: readonly import('../models/chat-view.model').ChatReaction[] | undefined,
  emoji: string
): readonly import('../models/chat-view.model').ChatReaction[] => {
  const list = reactions ?? [];
  const idx = list.findIndex(r => r.emoji === emoji);
  if (idx !== -1) {
    const existing = list[idx];
    if (existing.reacted) {
      const nextCount = existing.count - 1;
      if (nextCount <= 0) {
        return list.filter(r => r.emoji !== emoji);
      }
      const next = [...list];
      next[idx] = { ...existing, count: nextCount, reacted: false };
      return next;
    }
    const next = [...list];
    next[idx] = { ...existing, count: existing.count + 1, reacted: true };
    return next;
  }
  return [...list, { emoji, count: 1, reacted: true }];
};

const upsertReaction = (
  reactions: readonly import('../models/chat-view.model').ChatReaction[] | undefined,
  emoji: string,
  count: number,
  reacted: boolean
): readonly import('../models/chat-view.model').ChatReaction[] => {
  const list = reactions ?? [];
  if (count <= 0) {
    return list.filter(r => r.emoji !== emoji);
  }
  const idx = list.findIndex(r => r.emoji === emoji);
  const entry = { emoji, count, reacted };
  if (idx === -1) {
    return [...list, entry];
  }
  const next = [...list];
  next[idx] = entry;
  return next;
};

const applyReactionToMessages = (
  messages: readonly StoredMessage[],
  messageId: string,
  emoji: string
): StoredMessage[] =>
  messages.map(m =>
    m.id === messageId ? { ...m, reactions: patchReaction(m.reactions, emoji) } : m
  );

const applyReactionToChatMessages = (
  messages: readonly ChatMessage[],
  messageId: string,
  emoji: string
): ChatMessage[] =>
  messages.map(m =>
    m.id === messageId ? { ...m, reactions: patchReaction(m.reactions, emoji) } : m
  );

const applyServerReactionToMessages = (
  messages: readonly StoredMessage[],
  messageId: string,
  reaction: ReactionAggregateDto
): StoredMessage[] =>
  messages.map(m =>
    m.id === messageId
      ? {
          ...m,
          reactions: upsertReaction(m.reactions, reaction.emoji, reaction.count, reaction.reacted),
        }
      : m
  );

const applyServerReactionToChatMessages = (
  messages: readonly ChatMessage[],
  messageId: string,
  reaction: ReactionAggregateDto
): ChatMessage[] =>
  messages.map(m =>
    m.id === messageId
      ? {
          ...m,
          reactions: upsertReaction(m.reactions, reaction.emoji, reaction.count, reaction.reacted),
        }
      : m
  );

export const MessageStore = signalStore(
  { providedIn: 'root' },
  withState<MessageState>(initialMessageState),
  withComputed(store => ({
    activeChannelId: computed(() => store.activeChannel()?.id ?? null),
    activeChannelName: computed(() => store.activeChannel()?.name ?? ''),
    messageGroups: computed<ChatDateGroup[]>(() => groupByDate(store.messages())),
    channelHeader: computed<ChannelHeader>(() => {
      const channel = store.activeChannel();
      return {
        name: channel?.name ?? '',
        description: channel?.description ?? '',
        memberCount: channel?.memberCount ?? 0,
        isPrivate: channel?.isPrivate ?? false,
        members: store.channelMembers(),
      };
    }),
  })),
  withMethods(
    (
      store,
      messageService = inject(MessageService),
      channelsService = inject(ChannelsService),
      authStore = inject(AuthStore),
      workspaceStore = inject(WorkspaceStore),
      realtime = inject(WebSocketService),
      notificationSound = inject(NotificationSoundService)
    ) => {
      const workspaceId = (): string => workspaceStore.selectedWorkspace()?.id ?? '';
      const currentUserId = (): string | null => authStore.user()?.id ?? null;

      const membersByWorkspace = new Map<string, Map<string, MemberIdentity>>();
      const rawMembersByWorkspace = new Map<string, WorkspaceMemberDto[]>();
      const observedReplyIds = new Set<string>();
      const processedDeletions = new Set<string>();
      let unsubscribeFromChannel: (() => void) | null = null;
      let unsubscribeFromWorkspace: (() => void) | null = null;
      let listeningWorkspaceId = '';
      let pinsRequest = 0;
      let historyRequest = 0;
      let newerWalkCursor: string | null = null;
      let jumpInFlight = false;
      const typingByUser = new Map<string, string>();
      const typingTimers = new Map<string, ReturnType<typeof setTimeout>>();
      let typingTimer: ReturnType<typeof setTimeout> | null = null;
      let typingChannelId: string | null = null;

      const ensureMembers = async (wsId: string): Promise<ReadonlyMap<string, MemberIdentity>> => {
        const cached = membersByWorkspace.get(wsId);
        if (cached) {
          if (wsId === workspaceId() && store.workspaceMembers().length === 0) {
            const raw = rawMembersByWorkspace.get(wsId) ?? [];
            patchState(store, { workspaceMembers: raw });
          }
          return cached;
        }
        const members = await firstValueFrom(messageService.getWorkspaceMembers(wsId));
        const identities = new Map<string, MemberIdentity>();
        members.forEach(m =>
          identities.set(m.userId, {
            name: m.name,
            initials: TextUtils.initialsOf(m.name),
            username: m.username,
            roleName: m.roleName,
          })
        );
        membersByWorkspace.set(wsId, identities);
        rawMembersByWorkspace.set(wsId, members);
        if (wsId === workspaceId()) {
          patchState(store, { workspaceMembers: members });
        }
        return identities;
      };

      const membersFor = (wsId: string): ReadonlyMap<string, MemberIdentity> =>
        membersByWorkspace.get(wsId) ?? new Map();

      const resetPins = (): void => {
        pinsRequest += 1;
        patchState(store, initialPinsState);
      };

      const loadPinnedMessages = async (append = false): Promise<void> => {
        const wsId = workspaceId();
        const channelId = store.activeChannelId();
        if (!wsId || !channelId || store.directChannels().some(channel => channel.id === channelId))
          return;
        if (append && (store.pinsLoading() || !store.pinsHasMore())) return;
        const request = ++pinsRequest;
        const page = append ? store.pinsPage() + 1 : 0;
        patchState(store, { pinsLoading: true, pinsError: null });
        try {
          const response = await firstValueFrom(
            messageService.getPinnedMessages(wsId, channelId, page)
          );
          if (
            request !== pinsRequest ||
            wsId !== workspaceId() ||
            channelId !== store.activeChannelId()
          )
            return;
          const messages = toFlatMessages(
            response.messages,
            currentUserId(),
            membersFor(wsId),
            new Map()
          );
          patchState(store, state => ({
            pinnedMessages: append
              ? messages.reduce(
                  (items, message) => upsertMessage(items, message),
                  state.pinnedMessages
                )
              : messages,
            pinnedCount: response.totalCount,
            canManagePins: response.canManage,
            pinsHasMore: response.hasMore,
            pinsPage: page,
            pinsLoading: false,
          }));
        } catch (error) {
          if (
            request === pinsRequest &&
            channelId === store.activeChannelId() &&
            wsId === workspaceId()
          ) {
            patchState(store, {
              pinsLoading: false,
              pinsError: toMessageError(error),
              canManagePins: false,
            });
          }
        }
      };

      const resetHistoryState = (): void => {
        historyRequest += 1;
        newerWalkCursor = null;
        jumpInFlight = false;
        patchState(store, {
          isLoadingOlder: false,
          hasMoreOlder: false,
          isLoadingNewer: false,
          hasMoreNewer: false,
        });
      };

      const loadOlderMessages = async (): Promise<boolean> => {
        const wsId = workspaceId();
        const channelId = store.activeChannelId();
        if (!wsId || !channelId || jumpInFlight) return false;
        if (store.isLoadingOlder() || !store.hasMoreOlder()) return false;
        const oldest = store.messages()[0];
        if (!oldest) return false;
        const request = ++historyRequest;
        patchState(store, { isLoadingOlder: true, error: null });
        try {
          const dtos = await firstValueFrom(
            messageService.getMessages(wsId, channelId, {
              before: oldest.createdAt,
              limit: MESSAGE_PAGE_SIZE,
            })
          );
          if (
            request !== historyRequest ||
            channelId !== store.activeChannelId() ||
            wsId !== workspaceId()
          ) {
            return false;
          }
          const older = toFlatMessages(
            dtos.filter(dto => dto.parentId == null),
            currentUserId(),
            membersFor(wsId),
            new Map()
          );
          patchState(store, state => ({
            messages: prependMessages(state.messages, older),
            hasMoreOlder: dtos.length === MESSAGE_PAGE_SIZE,
            isLoadingOlder: false,
          }));
          return true;
        } catch (error) {
          if (
            request === historyRequest &&
            channelId === store.activeChannelId() &&
            wsId === workspaceId()
          ) {
            patchState(store, { isLoadingOlder: false, error: toMessageError(error) });
          }
          return false;
        }
      };

      const jumpToDate = async (date: string): Promise<boolean> => {
        const wsId = workspaceId();
        const channelId = store.activeChannelId();
        if (!wsId || !channelId || jumpInFlight || !DATE_ONLY_PATTERN.test(date)) return false;
        const request = ++historyRequest;
        newerWalkCursor = null;
        jumpInFlight = true;
        patchState(store, { isLoadingOlder: false, isLoadingNewer: false, error: null });
        try {
          const dayStart = `${date}T00:00:00`;
          const stillCurrent = (): boolean =>
            request === historyRequest &&
            channelId === store.activeChannelId() &&
            wsId === workspaceId();
          const [firstPage, probe] = await Promise.all([
            firstValueFrom(
              messageService.getMessages(wsId, channelId, {
                before: nextDayStart(date),
                limit: MESSAGE_PAGE_SIZE,
              })
            ),
            firstValueFrom(
              messageService.getMessages(wsId, channelId, {
                before: HISTORY_FUTURE_CURSOR,
                limit: MESSAGE_PAGE_SIZE,
              })
            ),
          ]);
          if (!stillCurrent()) return false;
          const pages: MessageResponseDto[][] = [firstPage];
          let reachedChannelStart = false;
          for (let iteration = 0; iteration <= MAX_HISTORY_WALK_ITERATIONS; iteration += 1) {
            const oldestPage = pages[pages.length - 1];
            const oldestRaw = oldestPage[0];
            if (!oldestRaw) {
              reachedChannelStart = true;
              break;
            }
            if (oldestRaw.createdAt < dayStart) {
              break;
            }
            if (oldestPage.length < MESSAGE_PAGE_SIZE) {
              reachedChannelStart = true;
              break;
            }
            if (iteration === MAX_HISTORY_WALK_ITERATIONS) break;
            const olderPage = await firstValueFrom(
              messageService.getMessages(wsId, channelId, {
                before: oldestRaw.createdAt,
                limit: MESSAGE_PAGE_SIZE,
              })
            );
            if (!stillCurrent()) return false;
            pages.push(olderPage);
          }
          const chronological = pages.slice().reverse().flat();
          const roots = chronological.filter(dto => dto.parentId == null);
          const trimmedToDayStart = roots.some(dto => dto.createdAt < dayStart);
          const messages = toFlatMessages(
            roots.filter(dto => dto.createdAt >= dayStart),
            currentUserId(),
            membersFor(wsId),
            new Map()
          );
          if (messages.length === 0) return false;
          const probeRoots = probe.filter(dto => dto.parentId == null);
          const latestRoot = probeRoots[probeRoots.length - 1];
          const hasMoreNewer = latestRoot ? !messages.some(m => m.id === latestRoot.id) : true;
          patchState(store, {
            messages,
            hasMoreOlder: trimmedToDayStart || !reachedChannelStart,
            hasMoreNewer,
            error: null,
          });
          return true;
        } catch (error) {
          if (
            request === historyRequest &&
            channelId === store.activeChannelId() &&
            wsId === workspaceId()
          ) {
            patchState(store, { error: toMessageError(error) });
          }
          return false;
        } finally {
          jumpInFlight = false;
        }
      };

      const loadNewerMessages = async (): Promise<boolean> => {
        const wsId = workspaceId();
        const channelId = store.activeChannelId();
        if (!wsId || !channelId || jumpInFlight) return false;
        if (store.isLoadingNewer() || !store.hasMoreNewer()) return false;
        const request = ++historyRequest;
        const windowOldest = store.messages()[0]?.createdAt ?? null;
        const windowIds = new Set(store.messages().map(message => message.id));
        const collected: StoredMessage[] = [];
        patchState(store, { isLoadingNewer: true, error: null });
        try {
          const members = membersFor(wsId);
          let connected = false;
          for (let iteration = 0; iteration < MAX_NEWER_ITERATIONS; iteration += 1) {
            const cursor = newerWalkCursor ?? HISTORY_FUTURE_CURSOR;
            const page = await firstValueFrom(
              messageService.getMessages(wsId, channelId, {
                before: cursor,
                limit: MESSAGE_PAGE_SIZE,
              })
            );
            if (
              request !== historyRequest ||
              channelId !== store.activeChannelId() ||
              wsId !== workspaceId()
            ) {
              return false;
            }
            if (page.length === 0) {
              connected = false;
              newerWalkCursor = null;
              break;
            }
            const pageMessages = toFlatMessages(
              page.filter(dto => dto.parentId == null),
              currentUserId(),
              members,
              new Map()
            );
            collected.push(...pageMessages);
            newerWalkCursor = page[0].createdAt;
            const overlapsWindow = pageMessages.some(message => windowIds.has(message.id));
            if (overlapsWindow || page.length < MESSAGE_PAGE_SIZE) {
              connected = true;
              break;
            }
          }
          if (!connected) {
            patchState(store, { isLoadingNewer: false });
            return false;
          }
          newerWalkCursor = null;
          const newerOnly = windowOldest
            ? collected.filter(message => message.createdAt >= windowOldest)
            : collected;
          patchState(store, state => ({
            messages: mergeChronological(state.messages, newerOnly),
            hasMoreNewer: false,
            isLoadingNewer: false,
          }));
          return true;
        } catch (error) {
          if (
            request === historyRequest &&
            channelId === store.activeChannelId() &&
            wsId === workspaceId()
          ) {
            patchState(store, { isLoadingNewer: false, error: toMessageError(error) });
          }
          return false;
        }
      };

      const returnToLatest = async (): Promise<boolean> => {
        const wsId = workspaceId();
        const channelId = store.activeChannelId();
        if (!wsId || !channelId || jumpInFlight) return false;
        const request = ++historyRequest;
        newerWalkCursor = null;
        patchState(store, { isLoadingNewer: true, error: null });
        try {
          const dtos = await firstValueFrom(
            messageService.getMessages(wsId, channelId, { limit: MESSAGE_PAGE_SIZE })
          );
          if (
            request !== historyRequest ||
            channelId !== store.activeChannelId() ||
            wsId !== workspaceId()
          ) {
            return false;
          }
          const messages = toFlatMessages(
            dtos.filter(dto => dto.parentId == null),
            currentUserId(),
            membersFor(wsId),
            new Map()
          );
          patchState(store, {
            messages,
            hasMoreOlder: dtos.length === MESSAGE_PAGE_SIZE,
            hasMoreNewer: false,
            isLoadingNewer: false,
            isLoadingOlder: false,
          });
          return true;
        } catch (error) {
          if (
            request === historyRequest &&
            channelId === store.activeChannelId() &&
            wsId === workspaceId()
          ) {
            patchState(store, { isLoadingNewer: false, error: toMessageError(error) });
          }
          return false;
        }
      };

      const applyPinnedFlag = (messageId: string, pinned: boolean): void => {
        patchState(store, state => ({
          messages: state.messages.map(message =>
            message.id === messageId ? { ...message, pinned } : message
          ),
          threadReplies: state.threadReplies.map(message =>
            message.id === messageId ? { ...message, pinned } : message
          ),
          threadRoot:
            state.threadRoot?.id === messageId ? { ...state.threadRoot, pinned } : state.threadRoot,
        }));
      };

      const stopListening = (): void => {
        if (unsubscribeFromChannel) {
          unsubscribeFromChannel();
          unsubscribeFromChannel = null;
        }
      };

      const clearTypingUser = (userId: string): void => {
        const timer = typingTimers.get(userId);
        if (timer) clearTimeout(timer);
        typingTimers.delete(userId);
        if (typingByUser.delete(userId)) {
          patchState(store, { typingNames: Array.from(typingByUser.values()) });
        }
      };

      const scheduleTypingExpiry = (userId: string): void => {
        const previous = typingTimers.get(userId);
        if (previous) clearTimeout(previous);
        typingTimers.set(
          userId,
          setTimeout(() => clearTypingUser(userId), TYPING_TIMEOUT_MS)
        );
      };

      const applyTypingEvent = (
        event: RealtimeMessageEvent,
        members: ReadonlyMap<string, MemberIdentity>
      ): void => {
        const userId = (event.payload as TypingPayload).userId;
        if (!userId || userId === currentUserId()) return;
        if (event.type === 'USER_STOPPED_TYPING') {
          clearTypingUser(userId);
          return;
        }
        const member = members.get(userId);
        const name = member?.name ?? `Usuario ${userId.slice(0, 4)}`;
        typingByUser.set(userId, name);
        scheduleTypingExpiry(userId);
        patchState(store, { typingNames: Array.from(typingByUser.values()) });
      };

      const publishTyping = (topic: string): void => {
        if (realtime.isConnected) {
          realtime.publish(topic);
        }
      };

      const stopTyping = (): void => {
        if (typingTimer) {
          clearTimeout(typingTimer);
          typingTimer = null;
        }
        if (typingChannelId) {
          publishTyping(typingStopTopic(typingChannelId));
          typingChannelId = null;
        }
      };

      const emitTypingActivity = (): void => {
        const channelId = store.activeChannel()?.id;
        if (!channelId) return;
        if (typingChannelId !== channelId) {
          publishTyping(typingStartTopic(channelId));
          typingChannelId = channelId;
        }
        if (typingTimer) clearTimeout(typingTimer);
        typingTimer = setTimeout(() => stopTyping(), TYPING_TIMEOUT_MS);
      };

      const clearTypingState = (): void => {
        typingTimers.forEach(timer => clearTimeout(timer));
        typingTimers.clear();
        typingByUser.clear();
        if (typingTimer) clearTimeout(typingTimer);
        typingTimer = null;
        typingChannelId = null;
        patchState(store, { typingNames: [] });
      };

      const stopListeningToWorkspace = (): void => {
        if (unsubscribeFromWorkspace) {
          unsubscribeFromWorkspace();
          unsubscribeFromWorkspace = null;
        }
        listeningWorkspaceId = '';
      };

      const applyWorkspaceEvent = (event: RealtimeWorkspaceEvent): void => {
        if (event.workspaceId !== workspaceId()) return;
        if (event.type !== 'CHANNEL_CREATED') return;
        const creator: ChannelMember = {
          userId: event.payload.createdBy,
          role: 'OWNER',
          joinedAt: event.payload.createdAt,
        };
        const channel = channelsService.toChannel(event.payload, [creator]);
        if (!channel.isPrivate) {
          Object.assign(channel, { isJoined: true, memberCount: channel.memberCount + 1 });
        }
        patchState(store, state =>
          state.channels.some(c => c.id === channel.id)
            ? state
            : { channels: [...state.channels, channel] }
        );
      };

      const listenToWorkspace = (wsId: string): void => {
        if (listeningWorkspaceId === wsId && unsubscribeFromWorkspace) return;
        stopListeningToWorkspace();
        listeningWorkspaceId = wsId;
        realtime.connect(getAccessToken() ?? '');
        unsubscribeFromWorkspace = realtime.subscribe<RealtimeWorkspaceEvent>(
          workspaceTopic(wsId),
          applyWorkspaceEvent
        );
      };

      const bumpThreadCount = (parentId: string): void => {
        patchState(store, state => ({
          messages: state.messages.map(m =>
            m.id === parentId ? { ...m, threadCount: (m.threadCount ?? 0) + 1 } : m
          ),
        }));
      };

      const applyMessageDeletion = (messageId: string, parentId?: string | null): void => {
        if (processedDeletions.has(messageId)) return;
        processedDeletions.add(messageId);
        patchState(store, state => {
          const dropCount = <T extends ChatMessage>(message: T): T => {
            if (!parentId || message.id !== parentId) return message;
            const count = (message.threadCount ?? 1) - 1;
            return { ...message, threadCount: count > 0 ? count : undefined };
          };
          return {
            messages: removeMessage(state.messages, messageId).map(dropCount),
            threadReplies: removeMessage(state.threadReplies, messageId).map(dropCount),
            threadRoot: state.threadRoot
              ? state.threadRoot.id === messageId
                ? null
                : dropCount(state.threadRoot)
              : null,
          };
        });
      };

      const setThreadFollowing = (threadId: string, following: boolean): void => {
        patchState(store, state => ({
          threadIsFollowing: following,
          threadRoot:
            state.threadRoot?.id === threadId
              ? { ...state.threadRoot, isFollowing: following }
              : state.threadRoot,
          messages: state.messages.map(message =>
            message.id === threadId ? { ...message, isFollowing: following } : message
          ),
        }));
      };

      const routeCreatedMessage = (parentId: string | null, message: StoredMessage): void => {
        const isNewReply = parentId != null && !observedReplyIds.has(message.id);
        if (parentId != null) observedReplyIds.add(message.id);
        const isReplyToOpenThread = parentId != null && parentId === store.threadRoot()?.id;
        if (isReplyToOpenThread) {
          patchState(store, state => ({
            threadReplies: upsertMessage(state.threadReplies, message),
          }));
          if (isNewReply) bumpThreadCount(parentId);
          return;
        }
        if (parentId != null) {
          if (isNewReply) bumpThreadCount(parentId);
          return;
        }
        if (store.hasMoreNewer()) return;
        patchState(store, state => ({
          messages: upsertMessage(state.messages, message),
        }));
      };

      const applyReactionEvent = (
        type: 'REACTION_ADDED' | 'REACTION_REMOVED',
        payload: ReactionPayload
      ): void => {
        const messageId = payload.messageId;
        const emoji = payload.emoji;
        if (!messageId || !emoji || typeof payload.count !== 'number') return;
        const isSelf = payload.userId === currentUserId();
        const resolveReacted = (
          reactions: readonly import('../models/chat-view.model').ChatReaction[] | undefined
        ): boolean =>
          isSelf
            ? type === 'REACTION_ADDED'
            : (reactions?.find(r => r.emoji === emoji)?.reacted ?? false);
        patchState(store, state => ({
          messages: state.messages.map(m =>
            m.id === messageId
              ? {
                  ...m,
                  reactions: upsertReaction(
                    m.reactions,
                    emoji,
                    payload.count,
                    resolveReacted(m.reactions)
                  ),
                }
              : m
          ),
          threadReplies: state.threadReplies.map(m =>
            m.id === messageId
              ? {
                  ...m,
                  reactions: upsertReaction(
                    m.reactions,
                    emoji,
                    payload.count,
                    resolveReacted(m.reactions)
                  ),
                }
              : m
          ),
          threadRoot:
            state.threadRoot && state.threadRoot.id === messageId
              ? {
                  ...state.threadRoot,
                  reactions: upsertReaction(
                    state.threadRoot.reactions,
                    emoji,
                    payload.count,
                    resolveReacted(state.threadRoot.reactions)
                  ),
                }
              : state.threadRoot,
        }));
      };

      const markRead = async (): Promise<void> => {
        const state = store.unreadState();
        const wsId = workspaceId();
        if (!state || state.unreadCount === 0 || !wsId || markReadInFlight) return;
        const conversationId = state.conversationId;
        markReadInFlight = true;
        try {
          await firstValueFrom(messageService.markConversationRead(wsId, conversationId));
        } catch {
          markReadInFlight = false;
          return;
        }
        markReadInFlight = false;
        if (store.activeChannelId() === conversationId && workspaceId() === wsId) {
          patchState(store, { unreadState: null });
        }
      };

      const fetchReadState = async (wsId: string, conversationId: string): Promise<void> => {
        try {
          const state = await firstValueFrom(messageService.getReadState(wsId, conversationId));
          if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
          patchState(store, {
            readState: Object.fromEntries(
              state.members.map(member => [member.userId, member.lastReadAt])
            ),
          });
        } catch {
          if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
          patchState(store, { readState: {} });
        }
      };

      const pendingSends = new Map<
        string,
        { content: string; fileItemIds: readonly string[]; conversationId: string }
      >();

      const setSendState = (tempId: string, sendState: MessageSendState | undefined): void => {
        patchState(store, state => ({
          messages: state.messages.map(m => (m.id === tempId ? { ...m, sendState } : m)),
        }));
      };

      const discardLocalMessage = (messageId: string): void => {
        patchState(store, state => ({
          messages: state.messages.filter(m => m.id !== messageId),
        }));
      };

      const deliverPending = async (tempId: string): Promise<boolean> => {
        const pending = pendingSends.get(tempId);
        const wsId = workspaceId();
        if (!pending || !wsId) return false;
        setSendState(tempId, 'sending');
        try {
          const members = membersFor(wsId);
          const dto = await firstValueFrom(
            messageService.sendMessage(wsId, pending.conversationId, pending.content, pending.fileItemIds)
          );
          pendingSends.delete(tempId);
          discardLocalMessage(tempId);
          if (store.activeChannelId() !== pending.conversationId) return true;
          const created = toFlatMessages([dto], currentUserId(), members, new Map());
          patchState(store, {
            messages: created.reduce((acc, m) => upsertMessage(acc, m), store.messages()),
            error: null,
          });
          return true;
        } catch {
          setSendState(tempId, 'failed');
          return false;
        }
      };

      const fetchUnreadState = async (wsId: string, conversationId: string): Promise<void> => {
        try {
          const state = await firstValueFrom(messageService.getUnreadState(wsId, conversationId));
          if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
          patchState(store, {
            unreadState: state.unreadCount > 0 ? state : null,
            unreadSummary: null,
            unreadSummaryError: null,
            conversationSummaryOpen: false,
            unreadSummaryLoading: false,
          });
        } catch {
          if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
          patchState(store, { unreadState: null });
        }
      };

      const applyRealtimeEvent = (
        event: RealtimeMessageEvent,
        members: ReadonlyMap<string, MemberIdentity>
      ): void => {
        if (event.conversationId !== store.activeChannel()?.id) {
          return;
        }
        if (event.type === 'USER_TYPING' || event.type === 'USER_STOPPED_TYPING') {
          applyTypingEvent(event, members);
          return;
        }
        if (event.type === 'CONVERSATION_READ') {
          const { userId, readAt } = event.payload as ConversationReadPayload;
          if (userId && readAt && userId !== currentUserId()) {
            patchState(store, state => ({ readState: { ...state.readState, [userId]: readAt } }));
          }
          return;
        }
        if (event.type === 'REACTION_ADDED' || event.type === 'REACTION_REMOVED') {
          applyReactionEvent(event.type, event.payload as ReactionPayload);
          return;
        }
        if (!event.payload?.userId) {
          return;
        }
        const payload = event.payload as MessageResponseDto;
        const message = toFlatMessage(payload, currentUserId(), members);

        switch (event.type) {
          case 'MESSAGE_PINNED':
          case 'MESSAGE_UNPINNED':
            applyPinnedFlag(payload.id, payload.pinned);
            void loadPinnedMessages();
            break;
          case 'MESSAGE_CREATED':
            routeCreatedMessage(payload.parentId, message);
            if (payload.userId !== currentUserId()) {
              notificationSound.play();
              const activeConversationId = store.activeChannel()?.id;
              const wsId = workspaceId();
              if (activeConversationId && wsId) {
                void fetchUnreadState(wsId, activeConversationId).then(() => {
                  if (viewingLatest && document.visibilityState === 'visible') void markRead();
                });
              }
            }
            break;
          case 'MESSAGE_UPDATED':
            patchState(store, state => ({
              messages: state.messages.map(m => (m.id === message.id ? message : m)),
              threadReplies: state.threadReplies.map(m => (m.id === message.id ? message : m)),
              threadRoot:
                state.threadRoot && state.threadRoot.id === message.id
                  ? (message as ChatMessage)
                  : state.threadRoot,
            }));
            if (store.pinnedCount() > 0) void loadPinnedMessages();
            break;
          case 'MESSAGE_DELETED':
            applyMessageDeletion(payload.id, payload.parentId ?? null);
            if (store.pinnedCount() > 0) void loadPinnedMessages();
            break;
        }
      };

      const unreadWatchers = new Map<string, () => void>();

      const setUnreadCount = (conversationId: string, count: number): void => {
        patchState(store, state => {
          const next = { ...state.unreadCounts };
          if (count > 0) {
            next[conversationId] = count;
          } else {
            delete next[conversationId];
          }
          return { unreadCounts: next };
        });
      };

      const onWatchedEvent = (event: RealtimeMessageEvent): void => {
        if (event.type !== 'MESSAGE_CREATED') return;
        if (event.conversationId === store.activeChannelId()) return;
        const payload = event.payload as MessageResponseDto;
        if (!payload?.userId || payload.userId === currentUserId()) return;
        setUnreadCount(event.conversationId, (store.unreadCounts()[event.conversationId] ?? 0) + 1);
      };

      const stopUnreadWatchers = (): void => {
        unreadWatchers.forEach(unsubscribe => unsubscribe());
        unreadWatchers.clear();
      };

      const syncUnreadWatchers = (): void => {
        const ids = new Set([
          ...store.channels().filter(channel => channel.isJoined).map(channel => channel.id),
          ...store.directChannels().map(channel => channel.id),
        ]);
        unreadWatchers.forEach((unsubscribe, id) => {
          if (!ids.has(id)) {
            unsubscribe();
            unreadWatchers.delete(id);
          }
        });
        if (!ids.size) return;
        realtime.connect(getAccessToken() ?? '');
        ids.forEach(id => {
          if (!unreadWatchers.has(id)) {
            unreadWatchers.set(
              id,
              realtime.subscribe<RealtimeMessageEvent>(conversationTopic(id), onWatchedEvent)
            );
          }
        });
      };

      const fetchUnreadCounts = async (wsId: string): Promise<void> => {
        try {
          const counts = await firstValueFrom(messageService.getUnreadCounts(wsId));
          if (workspaceId() !== wsId) return;
          const activeId = store.activeChannelId();
          patchState(store, {
            unreadCounts: Object.fromEntries(
              counts
                .filter(item => item.unreadCount > 0 && item.conversationId !== activeId)
                .map(item => [item.conversationId, item.unreadCount])
            ),
          });
        } catch {
          return;
        }
      };

      const trackUnread = (wsId: string): void => {
        syncUnreadWatchers();
        void fetchUnreadCounts(wsId);
      };

      const listenToChannel = (wsId: string, channelId: string): void => {
        stopListening();
        setUnreadCount(channelId, 0);
        const token = getAccessToken() ?? '';
        realtime.connect(token);
        unsubscribeFromChannel = realtime.subscribe<RealtimeMessageEvent>(
          conversationTopic(channelId),
          event => {
            const members = membersFor(wsId);
            applyRealtimeEvent(event, members);
          }
        );
      };

      const dmPartnerByConversation = new Map<string, string>();

      const toDirectChannel = (
        dto: ConversationResponseDto,
        partnerName: string,
        partnerUsername: string
      ): Channel => ({
        id: dto.id,
        name: partnerName,
        description: partnerUsername ? `@${partnerUsername}` : '',
        memberCount: dto.participantIds?.length ?? 0,
        isPrivate: true,
        isFavorite: false,
        isJoined: true,
        createdBy: '',
        createdAt: dto.createdAt,
        updatedAt: dto.updatedAt,
      });

      const toDirectItem = (
        conversationId: string,
        partnerId: string,
        partner: WorkspaceMemberDto | undefined,
        pinned = false
      ): DirectMessageItem => ({
        id: conversationId,
        name: partner?.name ?? 'Unknown',
        initials: partner ? TextUtils.initialsOf(partner.name) : '?',
        color: partner ? assignColor(partner.userId) : assignColor(partnerId || conversationId),
        status: UserStatus.OFFLINE,
        pinned,
      });

      const sortDirectItems = (items: readonly DirectMessageItem[]): DirectMessageItem[] =>
        [...items].sort((a, b) => Number(b.pinned ?? false) - Number(a.pinned ?? false));

      const activateDirect = async (conversationId: string): Promise<void> => {
        const wsId = workspaceId();
        const channel = store.directChannels().find(c => c.id === conversationId);
        if (!wsId || !channel) return;
        resetPins();
        resetHistoryState();
        observedReplyIds.clear();
        processedDeletions.clear();
        clearTypingState();
        patchState(store, {
          activeChannel: channel,
          threadRoot: null,
          threadReplies: [],
          highlightedReplyId: null,
          threadIsFollowing: null,
          isFollowLoading: false,
          isReactionLoading: false,
          isLoading: true,
          error: null,
          ...initialUnreadState,
        });
        try {
          const members = await ensureMembers(wsId);
          const dtos = await firstValueFrom(
            messageService.getMessages(wsId, conversationId, { limit: MESSAGE_PAGE_SIZE })
          );
          const messages = toFlatMessages(
            dtos.filter(d => d.parentId == null),
            currentUserId(),
            members,
            new Map()
          );
          const partnerId = dmPartnerByConversation.get(conversationId) ?? '';
          const identity = partnerId ? members.get(partnerId) : undefined;
          const partnerName = identity?.name ?? 'Unknown';
          const channelMembers: MemberAvatar[] = partnerId
            ? [
                {
                  initials: identity?.initials ?? TextUtils.initialsOf(partnerName),
                  color: assignColor(partnerId),
                },
              ]
            : [];
          listenToChannel(wsId, conversationId);
          patchState(store, {
            messages,
            channelMembers,
            isLoading: false,
            hasMoreOlder: dtos.length === MESSAGE_PAGE_SIZE,
          });
          await fetchUnreadState(wsId, conversationId);
          await fetchReadState(wsId, conversationId);
        } catch (error) {
          patchState(store, { isLoading: false, error: toMessageError(error) });
        }
      };

      const openThreadMessage = async (
        message: ChatMessage,
        highlightedReplyId: string | null
      ): Promise<void> => {
        const wsId = workspaceId();
        const conversationId = store.activeChannel()?.id;
        if (!wsId || !conversationId) return;
        const fallbackFollowing = message.isFollowing ?? false;
        patchState(store, {
          threadRoot: message,
          threadReplies: [],
          highlightedReplyId,
          threadIsFollowing: message.isFollowing ?? null,
          isFollowLoading: true,
          isReactionLoading: false,
          isLoading: true,
          error: null,
        });
        try {
          const members = await ensureMembers(wsId);
          const dtos = await firstValueFrom(
            messageService.getMessageReplies(wsId, conversationId, message.id)
          );
          dtos.forEach(reply => observedReplyIds.add(reply.id));
          const replies = toFlatMessages(dtos, currentUserId(), members, new Map());
          patchState(store, { threadReplies: replies, isLoading: false });
          try {
            const followRaw = await firstValueFrom(
              messageService.isFollowing(wsId, conversationId, message.id)
            );
            const following = resolveFollowing(followRaw, fallbackFollowing);
            setThreadFollowing(message.id, following);
            patchState(store, { isFollowLoading: false });
          } catch {
            setThreadFollowing(message.id, fallbackFollowing);
            patchState(store, { isFollowLoading: false });
          }
        } catch (error) {
          patchState(store, {
            isLoading: false,
            isFollowLoading: false,
            error: toMessageError(error),
          });
        }
      };

      return {
        loadPinnedMessages,
        loadOlderMessages,
        loadNewerMessages,
        jumpToDate,
        returnToLatest,

        openPins(): void {
          patchState(store, { pinsOpen: true });
          void loadPinnedMessages();
        },

        closePins(): void {
          patchState(store, { pinsOpen: false });
        },

        clearPinsError(): void {
          patchState(store, { pinsError: null });
        },

        async setMessagePinned(messageId: string, pinned: boolean): Promise<boolean> {
          const wsId = workspaceId();
          const channelId = store.activeChannelId();
          if (!wsId || !channelId || !store.canManagePins() || store.pinActionId()) return false;
          patchState(store, { pinActionId: messageId, pinsError: null });
          try {
            const response = await firstValueFrom(
              messageService.setMessagePinned(wsId, messageId, pinned)
            );
            if (channelId !== store.activeChannelId() || wsId !== workspaceId()) return false;
            applyPinnedFlag(response.id, response.pinned);
            await loadPinnedMessages();
            return true;
          } catch (error) {
            if (channelId === store.activeChannelId() && wsId === workspaceId()) {
              patchState(store, { pinsError: toMessageError(error) });
            }
            return false;
          } finally {
            if (channelId === store.activeChannelId() && wsId === workspaceId())
              patchState(store, { pinActionId: null });
          }
        },

        async loadUnreadState(wsId: string, conversationId: string): Promise<void> {
          await fetchUnreadState(wsId, conversationId);
        },

        async summarizeUnread(mode: SummaryMode = 'BASIC'): Promise<void> {
          const state = store.unreadState();
          const wsId = workspaceId();
          if (!state || state.unreadCount < MIN_UNREAD_FOR_SUMMARY || !wsId) return;
          if (store.unreadSummaryLoading()) return;
          const conversationId = state.conversationId;
          patchState(store, { unreadSummaryLoading: true, unreadSummaryError: null });
          try {
            const summary = await firstValueFrom(
              messageService.summarizeUnread(wsId, conversationId, mode)
            );
            if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
            patchState(store, { unreadSummary: summary, unreadSummaryLoading: false });
          } catch (error) {
            if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
            patchState(store, {
              unreadSummaryError: toSummaryError(error),
              unreadSummaryLoading: false,
            });
          }
        },

        openConversationSummary(): void {
          patchState(store, {
            conversationSummaryOpen: true,
            unreadSummary: null,
            unreadSummaryError: null,
          });
        },

        async summarizeConversation(mode: SummaryMode = 'BASIC'): Promise<void> {
          const conversationId = store.activeChannelId();
          const wsId = workspaceId();
          if (!conversationId || !wsId || store.unreadSummaryLoading()) return;
          patchState(store, { unreadSummaryLoading: true, unreadSummaryError: null });
          try {
            const summary = await firstValueFrom(
              messageService.summarizeConversation(wsId, conversationId, mode)
            );
            if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
            patchState(store, {
              unreadSummary: summary,
              unreadSummaryLoading: false,
              conversationSummaryOpen: false,
            });
          } catch (error) {
            if (store.activeChannelId() !== conversationId || workspaceId() !== wsId) return;
            patchState(store, {
              unreadSummaryError: toSummaryError(error),
              unreadSummaryLoading: false,
            });
          }
        },

        closeUnreadSummary(): void {
          patchState(store, {
            unreadSummary: null,
            unreadSummaryError: null,
            unreadSummaryLoading: false,
          });
        },

        setViewingLatest(value: boolean): void {
          viewingLatest = value;
        },

        async markConversationRead(): Promise<void> {
          await markRead();
        },


        resetChat(): void {
          resetPins();
          resetHistoryState();
          stopListening();
          clearTypingState();
          stopListeningToWorkspace();
          stopUnreadWatchers();
          observedReplyIds.clear();
          processedDeletions.clear();
          patchState(store, {
            unreadCounts: {},
            channels: [],
            directMessages: [],
            directChannels: [],
            activeChannel: null,
            messages: [],
            channelMembers: [],
            threadRoot: null,
            threadReplies: [],
            highlightedReplyId: null,
            threadIsFollowing: null,
            isFollowLoading: false,
            isReactionLoading: false,
            error: null,
            blockedUserIds: [],
            workspaceMembers: [],
            ...initialUnreadState,
          });
        },

        async loadChannels(): Promise<void> {
          const wsId = workspaceId();
          if (!wsId) return;
          patchState(store, { channels: [], isLoading: true, error: null });
          try {
            await ensureMembers(wsId);
            const channels = await firstValueFrom(channelsService.loadWithMembership(wsId));
            patchState(store, { channels, isLoading: false });
            listenToWorkspace(wsId);
            trackUnread(wsId);
          } catch (error) {
            patchState(store, { isLoading: false, error: toMessageError(error) });
          }
        },

        async loadDirectMessages(): Promise<void> {
          const wsId = workspaceId();
          const me = currentUserId();
          if (!wsId) return;
          patchState(store, { directMessages: [], directChannels: [], error: null });
          try {
            await ensureMembers(wsId);
            const [members, conversations] = await Promise.all([
              firstValueFrom(messageService.getWorkspaceMembers(wsId)),
              firstValueFrom(messageService.listDirectConversations(wsId)),
            ]);
            const memberById = new Map(members.map(m => [m.userId, m]));
            const items: DirectMessageItem[] = [];
            const channels: Channel[] = [];
            conversations.forEach(dto => {
              const participants = dto.participantIds ?? [];
              const partnerId = participants.find(id => id !== me) ?? participants[0] ?? '';
              const partner = memberById.get(partnerId);
              dmPartnerByConversation.set(dto.id, partnerId);
              items.push(toDirectItem(dto.id, partnerId, partner, dto.pinned));
              channels.push(
                toDirectChannel(dto, partner?.name ?? 'Unknown', partner?.username ?? '')
              );
            });
            patchState(store, { directMessages: sortDirectItems(items), directChannels: channels });
            trackUnread(wsId);
          } catch (error) {
            patchState(store, { error: toMessageError(error) });
          }
        },

        async selectDirectMessage(conversationId: string): Promise<void> {
          await activateDirect(conversationId);
        },

        async startDirectMessage(userId: string): Promise<boolean> {
          const wsId = workspaceId();
          if (!wsId) return false;
          try {
            await ensureMembers(wsId);
            const dto = await firstValueFrom(messageService.openDirectConversation(wsId, userId));
            const members = await firstValueFrom(messageService.getWorkspaceMembers(wsId));
            const partner = members.find(m => m.userId === userId);
            dmPartnerByConversation.set(dto.id, userId);
            const item = toDirectItem(dto.id, userId, partner, dto.pinned);
            const channel = toDirectChannel(dto, item.name, partner?.username ?? '');
            patchState(store, state => ({
              directMessages: sortDirectItems([
                item,
                ...state.directMessages.filter(dm => dm.id !== dto.id),
              ]),
              directChannels: [channel, ...state.directChannels.filter(c => c.id !== dto.id)],
            }));
            await activateDirect(dto.id);
            return true;
          } catch (error) {
            patchState(store, { error: toMessageError(error) });
            return false;
          }
        },

        async setDirectPinned(conversationId: string, pinned: boolean): Promise<boolean> {
          const wsId = workspaceId();
          if (!wsId) return false;
          const previous = store.directMessages();
          patchState(store, state => ({
            directMessages: sortDirectItems(
              state.directMessages.map(dm => (dm.id === conversationId ? { ...dm, pinned } : dm))
            ),
          }));
          try {
            await firstValueFrom(
              messageService.setDirectConversationPinned(wsId, conversationId, pinned)
            );
            return true;
          } catch (error) {
            patchState(store, { directMessages: previous, error: toMessageError(error) });
            return false;
          }
        },

        async selectChannel(channel: Channel): Promise<void> {
          resetPins();
          resetHistoryState();
          observedReplyIds.clear();
          processedDeletions.clear();
          clearTypingState();
          patchState(store, {
            activeChannel: channel,
            threadRoot: null,
            threadReplies: [],
            highlightedReplyId: null,
            threadIsFollowing: null,
            isFollowLoading: false,
            isReactionLoading: false,
            isLoading: true,
            error: null,
            ...initialUnreadState,
          });
          const wsId = workspaceId();
          if (!wsId) {
            stopListening();
            patchState(store, { isLoading: false, messages: [], channelMembers: [] });
            return;
          }
          try {
            const members = await ensureMembers(wsId);
            const [dtos, channelMemberDtos] = await Promise.all([
              firstValueFrom(
                messageService.getMessages(wsId, channel.id, { limit: MESSAGE_PAGE_SIZE })
              ),
              firstValueFrom(channelsService.getChannelMembers(wsId, channel.id)),
            ]);
            if (store.activeChannelId() !== channel.id || workspaceId() !== wsId) return;
            const messages = toFlatMessages(
              dtos.filter(d => d.parentId == null),
              currentUserId(),
              members,
              new Map()
            );
            const channelMembers: MemberAvatar[] = channelMemberDtos
              .map(m => {
                const identity = members.get(m.userId);
                const name = identity?.name ?? 'Unknown';
                return {
                  initials: identity?.initials ?? TextUtils.initialsOf(name),
                  color: assignColor(m.userId),
                };
              })
              .slice(0, 3);
            listenToChannel(wsId, channel.id);
            patchState(store, {
              messages,
              channelMembers,
              isLoading: false,
              hasMoreOlder: dtos.length === MESSAGE_PAGE_SIZE,
            });
            await loadPinnedMessages();
            await fetchUnreadState(wsId, channel.id);
            await fetchReadState(wsId, channel.id);
          } catch (error) {
            patchState(store, { isLoading: false, error: toMessageError(error) });
          }
        },

        async sendMessage(content: string, fileItemIds: readonly string[] = []): Promise<boolean> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          if (!wsId || !conversationId) return false;
          if (!content.trim() && !fileItemIds.length) return false;
          if (store.hasMoreNewer()) return false;
          stopTyping();
          const userId = currentUserId();
          if (!userId) return false;
          const tempId = `pending-${crypto.randomUUID()}`;
          const now = localIsoNow();
          const draft: MessageResponseDto = {
            id: tempId,
            conversationId,
            workspaceId: wsId,
            userId,
            parentId: null,
            content,
            messageType: MessageType.Text,
            edited: false,
            pinned: false,
            contentDeleted: false,
            createdAt: now,
            updatedAt: now,
            replyCount: 0,
            files: [],
          };
          const [optimistic] = toFlatMessages([draft], userId, membersFor(wsId), new Map());
          pendingSends.set(tempId, { content, fileItemIds, conversationId });
          patchState(store, {
            messages: upsertMessage(store.messages(), { ...optimistic, sendState: 'sending' }),
          });
          return deliverPending(tempId);
        },

        retrySend(tempId: string): Promise<boolean> {
          return deliverPending(tempId);
        },

        discardFailed(tempId: string): void {
          pendingSends.delete(tempId);
          discardLocalMessage(tempId);
        },

        async editMessage(messageId: string, content: string): Promise<boolean> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          if (!wsId || !conversationId || !content.trim()) return false;
          try {
            const members = membersFor(wsId);
            const dto = await firstValueFrom(
              messageService.updateMessage(wsId, conversationId, messageId, content)
            );
            const updated = toFlatMessages([dto], currentUserId(), members, new Map());
            const replace = <T extends { readonly id: string }>(
              list: readonly T[],
              next: readonly T[]
            ): T[] =>
              next.reduce(
                (acc, m) => acc.map(item => (item.id === m.id ? (m as T) : item)),
                list as T[]
              );
            patchState(store, state => {
              const root = state.threadRoot;
              const updatedRoot = root
                ? ((updated.find(m => m.id === root.id) as ChatMessage | undefined) ?? root)
                : null;
              return {
                messages: replace(state.messages, updated),
                threadReplies: replace(state.threadReplies, updated),
                threadRoot: updatedRoot,
                error: null,
              };
            });
            return true;
          } catch (error) {
            patchState(store, { error: toMessageError(error) });
            return false;
          }
        },

        async deleteMessage(messageId: string, parentId: string | null = null): Promise<boolean> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          if (!wsId || !conversationId) return false;
          try {
            await firstValueFrom(messageService.deleteMessage(wsId, conversationId, messageId));
            applyMessageDeletion(messageId, parentId);
            patchState(store, { error: null });
            if (store.pinnedCount() > 0) void loadPinnedMessages();
            return true;
          } catch (error) {
            patchState(store, { error: toMessageError(error) });
            return false;
          }
        },

        async openThread(message: ChatMessage): Promise<void> {
          await openThreadMessage(message, null);
        },

        async openThreadById(threadId: string, replyId: string | null = null): Promise<void> {
          if (store.threadRoot()?.id === threadId && store.threadReplies().length > 0) {
            patchState(store, { highlightedReplyId: replyId });
            return;
          }
          const loadedRoot = store.messages().find(message => message.id === threadId);
          if (loadedRoot) {
            await openThreadMessage(loadedRoot, replyId);
            return;
          }
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          if (!wsId || !conversationId) return;
          try {
            const members = await ensureMembers(wsId);
            const dto = await firstValueFrom(
              messageService.getMessageById(wsId, conversationId, threadId)
            );
            const root = toFlatMessage(dto, currentUserId(), members);
            await openThreadMessage(root, replyId);
          } catch (error) {
            patchState(store, { error: toMessageError(error), isLoading: false });
          }
        },

        closeThread(): void {
          patchState(store, {
            threadRoot: null,
            threadReplies: [],
            highlightedReplyId: null,
            threadIsFollowing: null,
            isFollowLoading: false,
            isReactionLoading: false,
          });
        },

        async sendReply(content: string, fileItemIds: readonly string[] = []): Promise<boolean> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          const root = store.threadRoot();
          if (!wsId || !conversationId || !root) return false;
          if (!content.trim() && !fileItemIds.length) return false;
          stopTyping();
          try {
            const members = membersFor(wsId);
            const dto = await firstValueFrom(
              messageService.sendReply(wsId, conversationId, root.id, content, fileItemIds)
            );
            const created = toFlatMessages([dto], currentUserId(), members, new Map());
            const isNewReply = !observedReplyIds.has(dto.id);
            observedReplyIds.add(dto.id);
            patchState(store, state => {
              const following = state.threadIsFollowing === false ? false : (dto.following ?? true);
              return {
                threadReplies: created.reduce(
                  (acc, m) => upsertMessage(acc, m),
                  state.threadReplies
                ),
                messages: state.messages.map(m =>
                  m.id === root.id
                    ? {
                        ...m,
                        threadCount: isNewReply ? (m.threadCount ?? 0) + 1 : m.threadCount,
                        isFollowing: following,
                      }
                    : m
                ),
                threadIsFollowing: following,
                threadRoot:
                  state.threadRoot?.id === root.id
                    ? { ...state.threadRoot, isFollowing: following }
                    : state.threadRoot,
                isFollowLoading: false,
                error: null,
              };
            });
            return true;
          } catch (error) {
            patchState(store, { error: toMessageError(error) });
            return false;
          }
        },

        async followThread(): Promise<void> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          const root = store.threadRoot();
          if (!wsId || !conversationId || !root) return;
          patchState(store, { isFollowLoading: true, error: null });
          try {
            await firstValueFrom(messageService.followThread(wsId, conversationId, root.id));
            setThreadFollowing(root.id, true);
            patchState(store, { isFollowLoading: false });
          } catch (error) {
            patchState(store, { isFollowLoading: false, error: toMessageError(error) });
          }
        },

        async unfollowThread(): Promise<void> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          const root = store.threadRoot();
          if (!wsId || !conversationId || !root) return;
          patchState(store, { isFollowLoading: true, error: null });
          try {
            await firstValueFrom(messageService.unfollowThread(wsId, conversationId, root.id));
            setThreadFollowing(root.id, false);
            patchState(store, { isFollowLoading: false });
          } catch (error) {
            patchState(store, { isFollowLoading: false, error: toMessageError(error) });
          }
        },

        async toggleFollow(): Promise<void> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          const root = store.threadRoot();
          if (!wsId || !conversationId || !root) return;
          const current = store.threadIsFollowing();
          const next = !(current ?? false);
          patchState(store, { threadIsFollowing: next, isFollowLoading: true, error: null });
          try {
            if (next) {
              await firstValueFrom(messageService.followThread(wsId, conversationId, root.id));
            } else {
              await firstValueFrom(messageService.unfollowThread(wsId, conversationId, root.id));
            }
            setThreadFollowing(root.id, next);
            patchState(store, { isFollowLoading: false });
          } catch (error) {
            patchState(store, {
              threadIsFollowing: current ?? false,
              isFollowLoading: false,
              error: toMessageError(error),
            });
          }
        },

        async toggleReaction(messageId: string, emoji: string): Promise<boolean> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          if (!wsId || !conversationId || !messageId || !emoji) return false;

          const inFlightKey = `${messageId}:${emoji}`;
          if (inFlightReactions.has(inFlightKey)) return false;
          inFlightReactions.add(inFlightKey);

          try {
            const allMessages = [...store.messages(), ...store.threadReplies()];
            const threadRoot = store.threadRoot();
            if (threadRoot?.id === messageId) allMessages.push(threadRoot as StoredMessage);
            const target = allMessages.find(m => m.id === messageId);
            const alreadyReacted =
              target?.reactions?.some(r => r.emoji === emoji && r.reacted) ?? false;

            const prevMessages = store.messages();
            const prevReplies = store.threadReplies();
            const prevRoot = store.threadRoot();

            patchState(store, state => ({
              isReactionLoading: true,
              error: null,
              messages: applyReactionToMessages(state.messages, messageId, emoji),
              threadReplies: applyReactionToChatMessages(state.threadReplies, messageId, emoji),
              threadRoot:
                state.threadRoot?.id === messageId
                  ? ({
                      ...state.threadRoot,
                      reactions: patchReaction(state.threadRoot.reactions, emoji),
                    } as ChatMessage)
                  : state.threadRoot,
            }));

            try {
              if (alreadyReacted) {
                await firstValueFrom(
                  messageService.removeReaction(wsId, conversationId, messageId, emoji)
                );
                patchState(store, { isReactionLoading: false });
              } else {
                const reaction = await firstValueFrom(
                  messageService.addReaction(wsId, conversationId, messageId, emoji)
                );
                if (reaction) {
                  patchState(store, state => ({
                    isReactionLoading: false,
                    messages: applyServerReactionToMessages(state.messages, messageId, reaction),
                    threadReplies: applyServerReactionToChatMessages(
                      state.threadReplies,
                      messageId,
                      reaction
                    ),
                    threadRoot:
                      state.threadRoot?.id === messageId
                        ? ({
                            ...state.threadRoot,
                            reactions: upsertReaction(
                              state.threadRoot.reactions,
                              reaction.emoji,
                              reaction.count,
                              reaction.reacted
                            ),
                          } as ChatMessage)
                        : state.threadRoot,
                  }));
                } else {
                  patchState(store, { isReactionLoading: false });
                }
              }
              return true;
            } catch (error) {
              patchState(store, {
                messages: prevMessages,
                threadReplies: prevReplies,
                threadRoot: prevRoot,
                isReactionLoading: false,
                error: toMessageError(error),
              });
              return false;
            }
          } finally {
            inFlightReactions.delete(inFlightKey);
          }
        },

        async refreshBlockStatus(userId: string): Promise<boolean> {
          const wsId = workspaceId();
          if (!wsId || !userId) return false;
          try {
            const status = await firstValueFrom(messageService.isUserBlocked(wsId, userId));
            const blocked = Boolean(status?.blocked);
            patchState(store, state => {
              const set = new Set(state.blockedUserIds);
              if (blocked) {
                set.add(userId);
              } else {
                set.delete(userId);
              }
              return { blockedUserIds: Array.from(set) };
            });
            return blocked;
          } catch (error) {
            patchState(store, { error: toMessageError(error) });
            return false;
          }
        },

        async setBlocked(userId: string, blocked: boolean): Promise<boolean> {
          const wsId = workspaceId();
          if (!wsId || !userId) return false;
          const previous = store.blockedUserIds();
          patchState(store, state => {
            const set = new Set(state.blockedUserIds);
            if (blocked) {
              set.add(userId);
            } else {
              set.delete(userId);
            }
            return { blockedUserIds: Array.from(set), isBlockActionLoading: true };
          });
          try {
            if (blocked) {
              await firstValueFrom(messageService.blockUser(wsId, userId));
            } else {
              await firstValueFrom(messageService.unblockUser(wsId, userId));
            }
            patchState(store, { isBlockActionLoading: false });
            return true;
          } catch (error) {
            patchState(store, {
              blockedUserIds: previous,
              isBlockActionLoading: false,
              error: toMessageError(error),
            });
            return false;
          }
        },

        typingActivity(): void {
          emitTypingActivity();
        },

        disconnectRealtime(): void {
          stopListening();
          clearTypingState();
          realtime.disconnect();
        },
      };
    }
  )
);
