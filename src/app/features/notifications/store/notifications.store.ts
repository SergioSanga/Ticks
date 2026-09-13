import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import {
  GROUP_LABELS,
  BackendNotificationDto,
  Notification,
  NotificationCounts,
  NotificationFilter,
  NotificationGroup,
  NotificationType,
  mapBackendNotification,
} from '../models/notification.model';
import { NotificationsService } from '../services/notifications.service';
import { ChannelsService, WorkspaceMemberDto } from '../../channels/services/channels.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { toErrorMessage } from '../../channels/utils/api-error.util';
import { TextUtils, assignColor } from '../../../utils';

export interface NotificationsState {
  readonly items: readonly Notification[];
  readonly activeFilter: NotificationFilter;
  readonly searchQuery: string;
  readonly isLoading: boolean;
  readonly isLoadingMore: boolean;
  readonly error: string | null;
  readonly unreadCount: number | null;
  readonly currentPage: number;
  readonly totalPages: number;
  readonly totalElements: number;
  readonly hasMore: boolean;
}

function filterNotifications(
  items: readonly Notification[],
  filter: NotificationFilter,
  searchQuery: string
): readonly Notification[] {
  let filtered = items;

  switch (filter) {
    case NotificationFilter.Unread:
      filtered = filtered.filter(n => !n.read);
      break;
    case NotificationFilter.Mentions:
      filtered = filtered.filter(n => n.type === NotificationType.Mention);
      break;
    case NotificationFilter.Tasks:
      filtered = filtered.filter(
        n => n.type === NotificationType.Task || n.type === NotificationType.TaskUpdate
      );
      break;
  }

  if (searchQuery) {
    const query = searchQuery.toLowerCase();
    filtered = filtered.filter(
      n =>
        n.user.name.toLowerCase().includes(query) ||
        n.title.toLowerCase().includes(query) ||
        (n.message ?? '').toLowerCase().includes(query) ||
        n.channel?.toLowerCase().includes(query)
    );
  }

  return filtered;
}

const initialNotificationsState: NotificationsState = {
  items: [],
  activeFilter: NotificationFilter.All,
  searchQuery: '',
  isLoading: false,
  isLoadingMore: false,
  error: null,
  unreadCount: null,
  currentPage: 0,
  totalPages: 0,
  totalElements: 0,
  hasMore: false,
};

const newestFirst = (a: Notification, b: Notification): number =>
  new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime();

const mergeById = (
  preferred: readonly Notification[],
  fallback: readonly Notification[]
): readonly Notification[] => {
  const merged = new Map<string, Notification>();
  [...preferred, ...fallback].forEach(notification => {
    if (!merged.has(notification.id)) merged.set(notification.id, notification);
  });
  return [...merged.values()].sort(newestFirst);
};

const resolveActors = async (
  items: readonly Notification[],
  channelsService: ChannelsService,
  workspaceStore: InstanceType<typeof WorkspaceStore>
): Promise<readonly Notification[]> => {
  const selectedWorkspaceId = workspaceStore.selectedWorkspace()?.id;
  const workspaceIds = new Set(
    items
      .filter(notification => notification.actorUserId)
      .map(notification => notification.workspaceId ?? selectedWorkspaceId)
      .filter((id): id is string => Boolean(id))
  );
  const membersByWorkspace = new Map<string, Map<string, WorkspaceMemberDto>>();
  await Promise.all(
    [...workspaceIds].map(async workspaceId => {
      try {
        const members = await firstValueFrom(channelsService.getWorkspaceMembers(workspaceId));
        membersByWorkspace.set(
          workspaceId,
          new Map(members.map(member => [member.userId, member]))
        );
      } catch {
        membersByWorkspace.set(workspaceId, new Map());
      }
    })
  );

  return items.map(n => {
    if (!n.actorUserId) {
      return n;
    }
    const workspaceId = n.workspaceId ?? selectedWorkspaceId;
    const member = workspaceId
      ? membersByWorkspace.get(workspaceId)?.get(n.actorUserId)
      : undefined;
    if (!member) {
      return n;
    }
    const name = member.name || member.username || n.user.name;
    return {
      ...n,
      user: {
        name,
        initials: TextUtils.initialsOf(name),
        color: assignColor(member.userId),
      },
    };
  });
};

export const NotificationsStore = signalStore(
  { providedIn: 'root' },
  withState(initialNotificationsState),
  withComputed(store => ({
    filteredItems: computed(() => {
      return filterNotifications(store.items(), store.activeFilter(), store.searchQuery());
    }),
    groupedItems: computed(() => {
      const filtered = filterNotifications(
        store.items(),
        store.activeFilter(),
        store.searchQuery()
      );

      const now = new Date();
      const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate());
      const yesterday = new Date(startOfToday);
      yesterday.setDate(yesterday.getDate() - 1);
      const weekStart = new Date(startOfToday);
      weekStart.setDate(weekStart.getDate() - weekStart.getDay());

      const groups: Record<NotificationGroup, Notification[]> = {
        [NotificationGroup.Today]: [],
        [NotificationGroup.Yesterday]: [],
        [NotificationGroup.ThisWeek]: [],
        [NotificationGroup.Older]: [],
      };

      for (const item of filtered) {
        const date = new Date(item.createdAt);
        if (date >= startOfToday) {
          groups[NotificationGroup.Today].push(item);
        } else if (date >= yesterday) {
          groups[NotificationGroup.Yesterday].push(item);
        } else if (date >= weekStart) {
          groups[NotificationGroup.ThisWeek].push(item);
        } else {
          groups[NotificationGroup.Older].push(item);
        }
      }

      return [
        {
          label: GROUP_LABELS.Today,
          id: NotificationGroup.Today,
          items: groups[NotificationGroup.Today],
        },
        {
          label: GROUP_LABELS.Yesterday,
          id: NotificationGroup.Yesterday,
          items: groups[NotificationGroup.Yesterday],
        },
        {
          label: GROUP_LABELS.ThisWeek,
          id: NotificationGroup.ThisWeek,
          items: groups[NotificationGroup.ThisWeek],
        },
        {
          label: GROUP_LABELS.Older,
          id: NotificationGroup.Older,
          items: groups[NotificationGroup.Older],
        },
      ].filter(g => g.items.length > 0);
    }),
    counts: computed((): NotificationCounts => {
      const items = store.items();
      return {
        all: items.length,
        unread: items.filter(n => !n.read).length,
        mentions: items.filter(n => n.type === NotificationType.Mention).length,
        tasks: items.filter(
          n => n.type === NotificationType.Task || n.type === NotificationType.TaskUpdate
        ).length,
      };
    }),
  })),
  withMethods(
    (
      store,
      notificationsService = inject(NotificationsService),
      channelsService = inject(ChannelsService),
      workspaceStore = inject(WorkspaceStore)
    ) => {
      let isLoadingFirstPage = false;
      let isLoadingUnreadCount = false;
      let sessionGeneration = 0;

      return {
        async loadNotifications(): Promise<void> {
          if (isLoadingFirstPage) return;
          isLoadingFirstPage = true;
          const requestGeneration = sessionGeneration;
          const itemsAtStart = store.items();
          const idsAtStart = new Set(itemsAtStart.map(item => item.id));
          patchState(store, { isLoading: true, error: null });
          try {
            if (!workspaceStore.selectedWorkspace()) {
              await workspaceStore.loadWorkspaces();
            }
            const result = await firstValueFrom(notificationsService.getNotifications(0));
            const enriched = await resolveActors(result.items, channelsService, workspaceStore);
            if (requestGeneration !== sessionGeneration) return;
            const concurrent = store.items().filter(item => !idsAtStart.has(item.id));
            patchState(store, {
              items: mergeById(concurrent, mergeById(enriched, itemsAtStart)),
              isLoading: false,
              currentPage: result.page.number,
              totalPages: result.page.totalPages,
              totalElements: Math.max(
                store.totalElements(),
                result.page.totalElements +
                  concurrent.filter(item => !enriched.some(loaded => loaded.id === item.id)).length
              ),
              hasMore: !result.page.last,
            });
          } catch (error) {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, { error: toErrorMessage(error), isLoading: false });
          } finally {
            if (requestGeneration === sessionGeneration) isLoadingFirstPage = false;
          }
        },

        async loadNextPage(): Promise<void> {
          if (store.isLoadingMore() || !store.hasMore()) {
            return;
          }
          patchState(store, { isLoadingMore: true, error: null });
          const requestGeneration = sessionGeneration;
          try {
            const nextPage = store.currentPage() + 1;
            const result = await firstValueFrom(notificationsService.getNotifications(nextPage));
            const enriched = await resolveActors(result.items, channelsService, workspaceStore);
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, {
              items: mergeById(store.items(), enriched),
              isLoadingMore: false,
              currentPage: result.page.number,
              totalPages: result.page.totalPages,
              totalElements: Math.max(store.totalElements(), result.page.totalElements),
              hasMore: !result.page.last,
            });
          } catch (error) {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, { error: toErrorMessage(error), isLoadingMore: false });
          }
        },

        async loadUnreadCount(force = false): Promise<void> {
          if (isLoadingUnreadCount || (!force && store.unreadCount() !== null)) {
            return;
          }
          isLoadingUnreadCount = true;
          const requestGeneration = sessionGeneration;
          try {
            const count = await firstValueFrom(notificationsService.getUnreadCount());
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, { unreadCount: count });
          } catch {
            return;
          } finally {
            if (requestGeneration === sessionGeneration) isLoadingUnreadCount = false;
          }
        },

        receiveNotification(dto: BackendNotificationDto): void {
          const notification = mapBackendNotification(dto);
          if (store.items().some(item => item.id === notification.id)) return;
          patchState(store, {
            items: mergeById([notification], store.items()),
            unreadCount: notification.read ? store.unreadCount() : (store.unreadCount() ?? 0) + 1,
            totalElements: store.totalElements() + 1,
          });
        },

        reset(): void {
          sessionGeneration++;
          isLoadingFirstPage = false;
          isLoadingUnreadCount = false;
          patchState(store, initialNotificationsState);
        },

        setFilter(filter: NotificationFilter): void {
          patchState(store, { activeFilter: filter });
        },

        setSearchQuery(query: string): void {
          patchState(store, { searchQuery: query });
        },

        async markAsRead(id: string): Promise<void> {
          const previous = store.items();
          const notification = previous.find(item => item.id === id);
          if (!notification || notification.read) return;
          const requestGeneration = sessionGeneration;
          const previousUnreadCount = store.unreadCount();
          patchState(store, {
            items: previous.map(n => (n.id === id ? { ...n, read: true } : n)),
            unreadCount: previousUnreadCount === null ? null : Math.max(0, previousUnreadCount - 1),
          });
          try {
            await firstValueFrom(notificationsService.markAsRead(id));
          } catch (error) {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, {
              items: previous,
              unreadCount: previousUnreadCount,
              error: toErrorMessage(error),
            });
          }
        },

        async markAllRead(): Promise<void> {
          const previous = store.items();
          const requestGeneration = sessionGeneration;
          const previousUnreadCount = store.unreadCount();
          patchState(store, {
            items: previous.map(n => ({ ...n, read: true })),
            unreadCount: 0,
          });
          try {
            await firstValueFrom(notificationsService.markAllRead());
          } catch (error) {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, {
              items: previous,
              unreadCount: previousUnreadCount,
              error: toErrorMessage(error),
            });
          }
        },
      };
    }
  )
);
