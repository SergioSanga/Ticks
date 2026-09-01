import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { AuthStore } from '../../auth/store/auth.store';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { ChannelsService } from '../../channels/services/channels.service';
import { Channel } from '../../channels/models/channel.model';
import { MessageService } from '../services/message.service';
import { ChatDateGroup, ChatMessage, ChannelHeader } from '../models/chat-view.model';
import { MemberAvatar } from '../../workspace/models/chat-view.model';
import {
  MemberIdentity,
  RealtimeMessageEvent,
  groupByDate,
  toFlatMessage,
  toFlatMessages,
} from '../utils/message.mapper';
import { TextUtils, assignColor } from '../../../utils';
import { WebSocketService } from '../../../core/services/websocket.service';
import { STORAGE_KEYS, conversationTopic } from '../../../core/constants';

type StoredMessage = ChatMessage & { readonly createdAt: string };

export interface MessageState {
  readonly channels: Channel[];
  readonly activeChannel: Channel | null;
  readonly messages: StoredMessage[];
  readonly channelMembers: MemberAvatar[];
  readonly threadRoot: ChatMessage | null;
  readonly threadReplies: ChatMessage[];
  readonly isLoading: boolean;
  readonly error: string | null;
}

const initialMessageState: MessageState = {
  channels: [],
  activeChannel: null,
  messages: [],
  channelMembers: [],
  threadRoot: null,
  threadReplies: [],
  isLoading: false,
  error: null,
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
      realtime = inject(WebSocketService)
    ) => {
      const workspaceId = (): string => workspaceStore.selectedWorkspace()?.id ?? '';
      const currentUserId = (): string | null => authStore.user()?.id ?? null;

      const membersByWorkspace = new Map<string, Map<string, MemberIdentity>>();
      let unsubscribeFromChannel: (() => void) | null = null;

      const ensureMembers = async (wsId: string): Promise<ReadonlyMap<string, MemberIdentity>> => {
        const cached = membersByWorkspace.get(wsId);
        if (cached) {
          return cached;
        }
        const members = await firstValueFrom(messageService.getWorkspaceMembers(wsId));
        const identities = new Map<string, MemberIdentity>();
        members.forEach(m =>
          identities.set(m.userId, {
            name: m.name,
            initials: TextUtils.initialsOf(m.name),
          })
        );
        membersByWorkspace.set(wsId, identities);
        return identities;
      };

      const membersFor = (wsId: string): ReadonlyMap<string, MemberIdentity> =>
        membersByWorkspace.get(wsId) ?? new Map();

      const stopListening = (): void => {
        if (unsubscribeFromChannel) {
          unsubscribeFromChannel();
          unsubscribeFromChannel = null;
        }
      };

      const routeCreatedMessage = (event: RealtimeMessageEvent, message: StoredMessage): void => {
        const isReplyToOpenThread =
          event.payload.parentId != null && event.payload.parentId === store.threadRoot()?.id;
        if (isReplyToOpenThread) {
          patchState(store, state => ({
            threadReplies: upsertMessage(state.threadReplies, message),
          }));
        } else if (event.payload.parentId == null) {
          patchState(store, state => ({
            messages: upsertMessage(state.messages, message),
          }));
        }
      };

      const applyRealtimeEvent = (
        event: RealtimeMessageEvent,
        members: ReadonlyMap<string, MemberIdentity>
      ): void => {
        if (event.conversationId !== store.activeChannel()?.id) {
          return;
        }
        const message = toFlatMessage(event.payload, currentUserId(), members);

        switch (event.type) {
          case 'MESSAGE_CREATED':
            routeCreatedMessage(event, message);
            break;
          case 'MESSAGE_UPDATED':
            patchState(store, state => ({
              messages: state.messages.map(m => (m.id === message.id ? message : m)),
              threadReplies: state.threadReplies.map(m => (m.id === message.id ? message : m)),
            }));
            break;
          case 'MESSAGE_DELETED':
            patchState(store, state => ({
              messages: removeMessage(state.messages, message.id),
              threadReplies: removeMessage(state.threadReplies, message.id),
            }));
            break;
        }
      };

      const listenToChannel = (wsId: string, channelId: string): void => {
        stopListening();
        const token = localStorage.getItem(STORAGE_KEYS.AUTH_TOKEN) ?? '';
        realtime.connect(token);
        unsubscribeFromChannel = realtime.subscribe<RealtimeMessageEvent>(
          conversationTopic(channelId),
          event => {
            const members = membersFor(wsId);
            applyRealtimeEvent(event, members);
          }
        );
      };

      return {
        async loadChannels(): Promise<void> {
          const wsId = workspaceId();
          if (!wsId) return;
          patchState(store, { isLoading: true, error: null });
          try {
            await ensureMembers(wsId);
            const channels = await firstValueFrom(channelsService.loadWithMembership(wsId));
            patchState(store, { channels, isLoading: false });
          } catch (error) {
            patchState(store, { isLoading: false, error: String(error) });
          }
        },

        async selectChannel(channel: Channel): Promise<void> {
          patchState(store, { activeChannel: channel, isLoading: true, error: null });
          const wsId = workspaceId();
          if (!wsId) {
            stopListening();
            patchState(store, { isLoading: false, messages: [], channelMembers: [] });
            return;
          }
          try {
            const members = await ensureMembers(wsId);
            const [dtos, channelMemberDtos] = await Promise.all([
              firstValueFrom(messageService.getMessages(wsId, channel.id)),
              firstValueFrom(channelsService.getChannelMembers(wsId, channel.id)),
            ]);
            const messages = toFlatMessages(dtos, currentUserId(), members, new Map());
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
            patchState(store, { messages, channelMembers, isLoading: false });
          } catch (error) {
            patchState(store, { isLoading: false, error: String(error) });
          }
        },

        async sendMessage(content: string): Promise<boolean> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          if (!wsId || !conversationId || !content.trim()) return false;
          try {
            const members = membersFor(wsId);
            const dto = await firstValueFrom(
              messageService.sendMessage(wsId, conversationId, content)
            );
            const created = toFlatMessages([dto], currentUserId(), members, new Map());
            patchState(store, {
              messages: [...store.messages(), ...created],
              error: null,
            });
            return true;
          } catch (error) {
            patchState(store, { error: String(error) });
            return false;
          }
        },

        async openThread(message: ChatMessage): Promise<void> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          if (!wsId || !conversationId) return;
          patchState(store, { threadRoot: message, threadReplies: [], isLoading: true });
          try {
            const members = await ensureMembers(wsId);
            const dtos = await firstValueFrom(
              messageService.getMessageReplies(wsId, conversationId, message.id)
            );
            const replies = toFlatMessages(dtos, currentUserId(), members, new Map());
            patchState(store, { threadReplies: replies, isLoading: false });
          } catch (error) {
            patchState(store, { isLoading: false, error: String(error) });
          }
        },

        closeThread(): void {
          patchState(store, { threadRoot: null, threadReplies: [] });
        },

        async sendReply(content: string): Promise<boolean> {
          const wsId = workspaceId();
          const conversationId = store.activeChannel()?.id;
          const root = store.threadRoot();
          if (!wsId || !conversationId || !root || !content.trim()) return false;
          try {
            const members = membersFor(wsId);
            const dto = await firstValueFrom(
              messageService.sendReply(wsId, conversationId, root.id, content)
            );
            const created = toFlatMessages([dto], currentUserId(), members, new Map());
            patchState(store, state => ({
              threadReplies: [...state.threadReplies, ...created],
              messages: state.messages.map(m =>
                m.id === root.id ? { ...m, threadCount: (m.threadCount ?? 0) + 1 } : m
              ),
              error: null,
            }));
            return true;
          } catch (error) {
            patchState(store, { error: String(error) });
            return false;
          }
        },

        disconnectRealtime(): void {
          stopListening();
          realtime.disconnect();
        },
      };
    }
  )
);
