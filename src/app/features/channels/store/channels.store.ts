import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import {
  AddMembersRequest,
  Channel,
  ChannelFilter,
  ChannelMemberDetail,
  CreateChannelRequest,
  UpdateChannelRequest,
} from '../models/channel.model';
import { ChannelsService } from '../services/channels.service';
import { resolveChannelMembers } from '../utils/member-resolver';
import { toErrorMessage } from '../utils/api-error.util';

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
  withMethods((store, channelsService = inject(ChannelsService)) => ({
    async loadChannels(workspaceId: string): Promise<void> {
      patchState(store, { isLoading: true, error: null });
      try {
        const channels = await firstValueFrom(channelsService.loadWithMembership(workspaceId));
        patchState(store, { channels, isLoading: false });
      } catch (error) {
        patchState(store, { error: toErrorMessage(error), isLoading: false });
      }
    },

    setFilter(filter: ChannelFilter): void {
      patchState(store, { filter });
    },

    setSearchQuery(query: string): void {
      patchState(store, { searchQuery: query });
    },

    selectChannel(channel: Channel | null): void {
      patchState(store, { selectedChannel: channel });
    },

    async createChannel(workspaceId: string, request: CreateChannelRequest): Promise<boolean> {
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
    },

    async updateChannel(
      workspaceId: string,
      channelId: string,
      request: UpdateChannelRequest
    ): Promise<boolean> {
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
    },

    async deleteChannel(workspaceId: string, channelId: string): Promise<boolean> {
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
    },

    async joinChannel(workspaceId: string, channelId: string): Promise<boolean> {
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
    },

    async leaveChannel(workspaceId: string, channelId: string): Promise<boolean> {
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
    },

    async setFavorite(
      workspaceId: string,
      channelId: string,
      isFavorite: boolean
    ): Promise<boolean> {
      patchState(store, { isLoading: true, error: null });
      try {
        if (isFavorite) {
          await firstValueFrom(channelsService.favoriteChannel(workspaceId, channelId));
        } else {
          await firstValueFrom(channelsService.unfavoriteChannel(workspaceId, channelId));
        }
        patchState(store, state => ({
          channels: state.channels.map(ch => (ch.id === channelId ? { ...ch, isFavorite } : ch)),
          isLoading: false,
        }));
        return true;
      } catch (error) {
        patchState(store, { error: toErrorMessage(error), isLoading: false });
        return false;
      }
    },

    async openDetailsPanel(workspaceId: string, channel: Channel): Promise<void> {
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
    },

    closeDetailsPanel(): void {
      patchState(store, {
        isDetailsPanelOpen: false,
        selectedChannelForDetails: null,
        channelMembers: [],
      });
    },

    setChannelMembers(members: ChannelMemberDetail[]): void {
      patchState(store, { channelMembers: members });
    },

    async addMembers(
      workspaceId: string,
      channelId: string,
      request: AddMembersRequest
    ): Promise<boolean> {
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
    },
  }))
);
