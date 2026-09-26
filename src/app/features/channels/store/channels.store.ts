import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import {
  AddMembersRequest,
  Channel,
  ChannelFilter,
  ChannelMemberDetail,
  CreateChannelRequest,
  RealtimeWorkspaceEvent,
  UpdateChannelRequest,
} from '../models/channel.model';
import { ChannelsService } from '../services/channels.service';
import { resolveChannelMembers } from '../utils/member-resolver';
import { toErrorMessage } from '../utils/api-error.util';
import { WebSocketService } from '../../../core/services/websocket.service';
import { workspaceTopic } from '../../../core/constants/websocket.constants';
import { getAccessToken } from '../../../core/auth-storage';

export interface ChannelsState {
  readonly channels: Channel[];
  readonly selectedChannel: Channel | null;
  readonly filter: ChannelFilter;
  readonly searchQuery: string;
  readonly isLoading: boolean;
  readonly error: string | null;
  readonly isDetailsPanelOpen: boolean;
  readonly selectedChannelForDetails: Channel | null;
  readonly channelMembers: ChannelMemberDetail[];
  readonly isMembersLoading: boolean;
}

const initialChannelsState: ChannelsState = {
  channels: [],
  selectedChannel: null,
  filter: 'all',
  searchQuery: '',
  isLoading: false,
  error: null,
  isDetailsPanelOpen: false,
  selectedChannelForDetails: null,
  channelMembers: [],
  isMembersLoading: false,
};

export const ChannelsStore = signalStore(
  { providedIn: 'root' },
  withState(initialChannelsState),
  withComputed(store => ({
    filteredChannels: computed(() => {
      const channels = store.channels();
      const filter = store.filter();
      const searchQuery = store.searchQuery().toLowerCase();

      let filtered = channels;

      switch (filter) {
        case 'favorites':
          filtered = filtered.filter(ch => ch.isFavorite);
          break;
        case 'joined':
          filtered = filtered.filter(ch => ch.isJoined);
          break;
        case 'public':
          filtered = filtered.filter(ch => !ch.isPrivate);
          break;
        case 'private':
          filtered = filtered.filter(ch => ch.isPrivate);
          break;
      }

      if (searchQuery) {
        filtered = filtered.filter(
          ch =>
            ch.name.toLowerCase().includes(searchQuery) ||
            ch.description.toLowerCase().includes(searchQuery)
        );
      }

      return filtered;
    }),
    channelCounts: computed(() => {
      const channels = store.channels();
      return {
        all: channels.length,
        favorites: channels.filter(ch => ch.isFavorite).length,
        joined: channels.filter(ch => ch.isJoined).length,
        public: channels.filter(ch => !ch.isPrivate).length,
        private: channels.filter(ch => ch.isPrivate).length,
      };
    }),
  })),
  withMethods(
    (
      store,
      channelsService = inject(ChannelsService),
      ws = inject(WebSocketService)
    ) => {
      let unsubscribeFromWorkspace: (() => void) | null = null;
      let listeningWorkspaceId = '';

      const stopListeningToWorkspace = (): void => {
        if (unsubscribeFromWorkspace) {
          unsubscribeFromWorkspace();
          unsubscribeFromWorkspace = null;
          listeningWorkspaceId = '';
        }
      };

      const listenToWorkspace = (wsId: string): void => {
        if (listeningWorkspaceId === wsId && unsubscribeFromWorkspace) return;
        stopListeningToWorkspace();
        listeningWorkspaceId = wsId;
        ws.connect(getAccessToken() ?? '');
        unsubscribeFromWorkspace = ws.subscribe<RealtimeWorkspaceEvent>(
          workspaceTopic(wsId),
          (event) => {
            if (event.type === 'CHANNEL_CREATED') {
              const channel = channelsService.toChannel(event.payload);
              // Auto-join public channels for all workspace members
              if (!channel.isPrivate) {
                Object.assign(channel, { isJoined: true, memberCount: channel.memberCount + 1 });
              }
              patchState(store, state =>
                state.channels.some(c => c.id === channel.id)
                  ? state
                  : { channels: [...state.channels, channel] }
              );
            }
          }
        );
      };

      const loadChannels = async (workspaceId: string): Promise<void> => {
        stopListeningToWorkspace();
        patchState(store, { isLoading: true, error: null });
        try {
          const channels = await firstValueFrom(channelsService.loadWithMembership(workspaceId));
          patchState(store, { channels, isLoading: false });
          listenToWorkspace(workspaceId);
        } catch (error) {
          patchState(store, { error: toErrorMessage(error), isLoading: false });
        }
      };

      const setFilter = (filter: ChannelFilter): void => {
        patchState(store, { filter });
      };

      const setSearchQuery = (query: string): void => {
        patchState(store, { searchQuery: query });
      };

      const selectChannel = (channel: Channel | null): void => {
        patchState(store, { selectedChannel: channel });
      };

      const createChannel = async (workspaceId: string, request: CreateChannelRequest): Promise<boolean> => {
        patchState(store, { isLoading: true, error: null });
        try {
          const newChannel = await firstValueFrom(
            channelsService.createChannel(workspaceId, request)
          );
          patchState(store, state => ({
            channels: [...state.channels, { ...newChannel, isJoined: true, memberCount: 1 }],
            isLoading: false,
          }));
          return true;
        } catch (error) {
          patchState(store, { error: toErrorMessage(error), isLoading: false });
          return false;
        }
      };

      const updateChannel = async (
        workspaceId: string,
        channelId: string,
        request: UpdateChannelRequest
      ): Promise<boolean> => {
        patchState(store, { isLoading: true, error: null });
        try {
          const updatedChannel = await firstValueFrom(
            channelsService.updateChannel(workspaceId, channelId, request)
          );
          patchState(store, state => ({
            channels: state.channels.map(ch =>
              ch.id === channelId
                ? { ...updatedChannel, isJoined: ch.isJoined, memberCount: ch.memberCount }
                : ch
            ),
            isLoading: false,
          }));
          return true;
        } catch (error) {
          patchState(store, { error: toErrorMessage(error), isLoading: false });
          return false;
        }
      };

      const deleteChannel = async (workspaceId: string, channelId: string): Promise<boolean> => {
        patchState(store, { isLoading: true, error: null });
        try {
          await firstValueFrom(channelsService.deleteChannel(workspaceId, channelId));
          patchState(store, state => ({
            channels: state.channels.filter(ch => ch.id !== channelId),
            isLoading: false,
          }));
          return true;
        } catch (error) {
          patchState(store, { error: toErrorMessage(error), isLoading: false });
          return false;
        }
      };

      const joinChannel = async (workspaceId: string, channelId: string): Promise<boolean> => {
        patchState(store, { isLoading: true, error: null });
        try {
          const updatedChannel = await firstValueFrom(
            channelsService.joinChannel(workspaceId, channelId)
          );
          patchState(store, state => ({
            channels: state.channels.map(ch =>
              ch.id === channelId
                ? { ...updatedChannel, isJoined: true, memberCount: ch.memberCount + 1 }
                : ch
            ),
            isLoading: false,
          }));
          return true;
        } catch (error) {
          patchState(store, { error: toErrorMessage(error), isLoading: false });
          return false;
        }
      };

      const leaveChannel = async (workspaceId: string, channelId: string): Promise<boolean> => {
        patchState(store, { isLoading: true, error: null });
        try {
          await firstValueFrom(channelsService.leaveChannel(workspaceId, channelId));
          patchState(store, state => ({
            channels: state.channels.map(ch =>
              ch.id === channelId ? { ...ch, isJoined: false, memberCount: ch.memberCount - 1 } : ch
            ),
            isLoading: false,
          }));
          return true;
        } catch (error) {
          patchState(store, { error: toErrorMessage(error), isLoading: false });
          return false;
        }
      };

      const setFavorite = async (
        workspaceId: string,
        channelId: string,
        isFavorite: boolean
      ): Promise<boolean> => {
        const applyFavorite = (value: boolean): void =>
          patchState(store, state => ({
            channels: state.channels.map(ch =>
              ch.id === channelId ? { ...ch, isFavorite: value } : ch
            ),
          }));
        applyFavorite(isFavorite);
        patchState(store, { error: null });
        try {
          if (isFavorite) {
            await firstValueFrom(channelsService.favoriteChannel(workspaceId, channelId));
          } else {
            await firstValueFrom(channelsService.unfavoriteChannel(workspaceId, channelId));
          }
          return true;
        } catch (error) {
          applyFavorite(!isFavorite);
          patchState(store, { error: toErrorMessage(error) });
          return false;
        }
      };

      const openDetailsPanel = async (workspaceId: string, channel: Channel): Promise<void> => {
        patchState(store, {
          isDetailsPanelOpen: true,
          selectedChannelForDetails: channel,
          channelMembers: [],
          isMembersLoading: true,
        });
        try {
          const [channelMembers, workspaceMembers] = await Promise.all([
            firstValueFrom(channelsService.getChannelMembers(workspaceId, channel.id)),
            firstValueFrom(channelsService.getWorkspaceMembers(workspaceId)),
          ]);
          const resolved = resolveChannelMembers(channelMembers, workspaceMembers);
          patchState(store, { channelMembers: resolved, isMembersLoading: false });
        } catch {
          patchState(store, { isMembersLoading: false });
        }
      };

      const closeDetailsPanel = (): void => {
        patchState(store, {
          isDetailsPanelOpen: false,
          selectedChannelForDetails: null,
          channelMembers: [],
        });
      };

      const setChannelMembers = (members: ChannelMemberDetail[]): void => {
        patchState(store, { channelMembers: members });
      };

      const addMembers = async (
        workspaceId: string,
        channelId: string,
        request: AddMembersRequest
      ): Promise<boolean> => {
        try {
          await firstValueFrom(channelsService.addMembers(workspaceId, channelId, request));
          const [channelMembers, workspaceMembers] = await Promise.all([
            firstValueFrom(channelsService.getChannelMembers(workspaceId, channelId)),
            firstValueFrom(channelsService.getWorkspaceMembers(workspaceId)),
          ]);
          const resolved = resolveChannelMembers(channelMembers, workspaceMembers);
          patchState(store, state => ({
            channelMembers: resolved,
            channels: state.channels.map(ch =>
              ch.id === channelId ? { ...ch, memberCount: resolved.length } : ch
            ),
          }));
          return true;
        } catch {
          return false;
        }
      };

      return {
        loadChannels,
        setFilter,
        setSearchQuery,
        selectChannel,
        createChannel,
        updateChannel,
        deleteChannel,
        joinChannel,
        leaveChannel,
        setFavorite,
        openDetailsPanel,
        closeDetailsPanel,
        setChannelMembers,
        addMembers,
        stopListeningToWorkspace,
      };
    }
  )
);