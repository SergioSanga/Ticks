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
  NotificationGroupData,
  NotificationType,
  mapBackendNotification,
} from '../models/notification.model';
import { NotificationsService, NOTIFICATIONS_PAGE_SIZE } from '../services/notifications.service';
import { clusterNotifications } from '../utils/notification-grouping';
import { NotificationSoundService } from '../services/notification-sound.service';
import { ChannelsService, WorkspaceMemberDto } from '../../channels/services/channels.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { toErrorMessage } from '../../channels/utils/api-error.util';
import { TextUtils, assignColor } from '../../../utils';

export const RECENT_ITEMS_LIMIT = 10;
export const MAX_LOAD_PAGES = 50;

export interface NotificationsState {
  readonly items: readonly Notification[];
  readonly latestItems: readonly Notification[];
  readonly activeFilter: NotificationFilter;
  readonly searchQuery: string;
  readonly isLoading: boolean;
  readonly isLoadingRecent: boolean;
  readonly error: string | null;
  readonly unreadCount: number | null;
  readonly page: number;
  readonly expandedClusterKeys: readonly string[];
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

function groupNotificationsByDate(
  items: readonly Notification[]
): readonly NotificationGroupData[] {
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

  for (const item of items) {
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

  const bucket = (
    id: NotificationGroup,
    label: string,
    bucketItems: Notification[]
  ): NotificationGroupData => ({
    label,
    id,
    items: bucketItems,
    clusters: clusterNotifications(bucketItems),
  });

  return [
    bucket(NotificationGroup.Today, GROUP_LABELS.Today, groups[NotificationGroup.Today]),
    bucket(
      NotificationGroup.Yesterday,
      GROUP_LABELS.Yesterday,
      groups[NotificationGroup.Yesterday]
    ),
    bucket(NotificationGroup.ThisWeek, GROUP_LABELS.ThisWeek, groups[NotificationGroup.ThisWeek]),
    bucket(NotificationGroup.Older, GROUP_LABELS.Older, groups[NotificationGroup.Older]),
  ].filter(g => g.items.length > 0);
}

const initialNotificationsState: NotificationsState = {
  items: [],
  latestItems: [],
  activeFilter: NotificationFilter.All,
  searchQuery: '',
  isLoading: false,
  isLoadingRecent: false,
  error: null,
  unreadCount: null,
  page: 0,
  expandedClusterKeys: [],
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

const mergeLatest = (items: readonly Notification[]): readonly Notification[] =>
  mergeById(items, []).slice(0, RECENT_ITEMS_LIMIT);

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
  withComputed(store => {
    const filtered = () =>
      filterNotifications(store.items(), store.activeFilter(), store.searchQuery());
    const total = () => filtered().length;
    const totalPages = () => Math.max(1, Math.ceil(total() / NOTIFICATIONS_PAGE_SIZE));
    const currentPage = () => Math.min(store.page(), totalPages() - 1);
    const paginatedItems = () =>
      filtered().slice(
        currentPage() * NOTIFICATIONS_PAGE_SIZE,
        (currentPage() + 1) * NOTIFICATIONS_PAGE_SIZE
      );

    return {
      filteredItems: computed(filtered),
      totalElements: computed(total),
      totalPages: computed(totalPages),
      currentPage: computed(currentPage),
      paginatedItems: computed(paginatedItems),
      groupedItems: computed(() => groupNotificationsByDate(paginatedItems())),
      expandedClusterKeySet: computed(() => new Set(store.expandedClusterKeys())),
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
      hasNextPage: computed(() => currentPage() < totalPages() - 1),
      hasPreviousPage: computed(() => currentPage() > 0),
    };
  }),
  withMethods(
    (
      store,
      notificationsService = inject(NotificationsService),
      channelsService = inject(ChannelsService),
      workspaceStore = inject(WorkspaceStore),
      notificationSound = inject(NotificationSoundService)
    ) => {
      let isLoadingAll = false;
      let isLoadingRecent = false;
      let isLoadingUnreadCount = false;
      let sessionGeneration = 0;

      const loadAll = async (): Promise<void> => {
        if (isLoadingAll) return;
        isLoadingAll = true;
        const requestGeneration = sessionGeneration;
        patchState(store, { isLoading: true, error: null });
        try {
          if (!workspaceStore.selectedWorkspace()) {
            await workspaceStore.loadWorkspaces();
          }
          const collected: Notification[] = [];
          for (let page = 0; page < MAX_LOAD_PAGES; page++) {
            const result = await firstValueFrom(notificationsService.getNotifications(page));
            if (requestGeneration !== sessionGeneration) return;
            const enriched = await resolveActors(result.items, channelsService, workspaceStore);
            if (requestGeneration !== sessionGeneration) return;
            collected.push(...enriched);
            if (result.page.last) break;
          }
          patchState(store, {
            items: mergeById(collected, store.items()),
            isLoading: false,
          });
        } catch (error) {
          if (requestGeneration !== sessionGeneration) return;
          patchState(store, { error: toErrorMessage(error), isLoading: false });
        } finally {
          if (requestGeneration === sessionGeneration) isLoadingAll = false;
        }
      };

      return {
        loadNotifications: loadAll,

        async refreshRecent(): Promise<void> {
          if (isLoadingRecent) return;
          isLoadingRecent = true;
          const requestGeneration = sessionGeneration;
          patchState(store, { isLoadingRecent: true });
          try {
            if (!workspaceStore.selectedWorkspace()) {
              await workspaceStore.loadWorkspaces();
            }
            const result = await firstValueFrom(notificationsService.getNotifications(0));
            const enriched = await resolveActors(result.items, channelsService, workspaceStore);
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, {
              latestItems: mergeLatest([...store.latestItems(), ...enriched]),
              isLoadingRecent: false,
            });
          } catch {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, { isLoadingRecent: false });
          } finally {
            if (requestGeneration === sessionGeneration) isLoadingRecent = false;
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

        async receiveNotification(dto: BackendNotificationDto): Promise<void> {
          const notification = mapBackendNotification(dto);
          const alreadyKnown =
            store.items().some(item => item.id === notification.id) ||
            store.latestItems().some(item => item.id === notification.id);
          if (alreadyKnown) return;
          notificationSound.play();
          patchState(store, {
            items: mergeById([notification], store.items()),
            latestItems: mergeLatest([notification, ...store.latestItems()]),
            unreadCount: notification.read ? store.unreadCount() : (store.unreadCount() ?? 0) + 1,
          });
          if (!workspaceStore.selectedWorkspace() && !notification.workspaceId) {
            await workspaceStore.loadWorkspaces();
          }
          const [enriched] = await resolveActors([notification], channelsService, workspaceStore);
          if (!enriched || enriched.user.name === notification.user.name) return;
          const applyActor = (list: readonly Notification[]): readonly Notification[] =>
            list.map(item =>
              item.id === notification.id ? { ...item, user: enriched.user } : item
            );
          patchState(store, {
            items: applyActor(store.items()),
            latestItems: applyActor(store.latestItems()),
          });
        },

        reset(): void {
          sessionGeneration++;
          isLoadingAll = false;
          isLoadingRecent = false;
          isLoadingUnreadCount = false;
          patchState(store, initialNotificationsState);
        },

        setFilter(filter: NotificationFilter): void {
          patchState(store, { activeFilter: filter, page: 0, expandedClusterKeys: [] });
        },

        setSearchQuery(query: string): void {
          patchState(store, { searchQuery: query, page: 0, expandedClusterKeys: [] });
        },

        setPage(page: number): void {
          const clamped = Math.max(0, Math.min(page, store.totalPages() - 1));
          patchState(store, { page: clamped, expandedClusterKeys: [] });
        },

        toggleCluster(key: string): void {
          const keys = store.expandedClusterKeys();
          patchState(store, {
            expandedClusterKeys: keys.includes(key)
              ? keys.filter(existing => existing !== key)
              : [...keys, key],
          });
        },

        async markAsRead(id: string): Promise<void> {
          const previousItems = store.items();
          const previousLatest = store.latestItems();
          const notification =
            previousItems.find(item => item.id === id) ??
            previousLatest.find(item => item.id === id);
          if (!notification || notification.read) return;
          const requestGeneration = sessionGeneration;
          const previousUnreadCount = store.unreadCount();
          const markRead = (list: readonly Notification[]): readonly Notification[] =>
            list.map(n => (n.id === id ? { ...n, read: true } : n));
          patchState(store, {
            items: markRead(previousItems),
            latestItems: markRead(previousLatest),
            unreadCount: previousUnreadCount === null ? null : Math.max(0, previousUnreadCount - 1),
          });
          try {
            await firstValueFrom(notificationsService.markAsRead(id));
          } catch (error) {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, {
              items: previousItems,
              latestItems: previousLatest,
              unreadCount: previousUnreadCount,
              error: toErrorMessage(error),
            });
          }
        },

        async markGroupRead(ids: readonly string[]): Promise<void> {
          const idSet = new Set(ids);
          const previousItems = store.items();
          const previousLatest = store.latestItems();
          const previousUnreadCount = store.unreadCount();
          const unreadIds = previousItems
            .filter(item => idSet.has(item.id) && !item.read)
            .map(item => item.id);
          if (unreadIds.length === 0) return;
          const requestGeneration = sessionGeneration;
          const markRead = (list: readonly Notification[]): readonly Notification[] =>
            list.map(n => (idSet.has(n.id) ? { ...n, read: true } : n));
          patchState(store, {
            items: markRead(previousItems),
            latestItems: markRead(previousLatest),
            unreadCount:
              previousUnreadCount === null
                ? null
                : Math.max(0, previousUnreadCount - unreadIds.length),
          });
          try {
            await Promise.all(
              unreadIds.map(id => firstValueFrom(notificationsService.markAsRead(id)))
            );
          } catch (error) {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, {
              items: previousItems,
              latestItems: previousLatest,
              unreadCount: previousUnreadCount,
              error: toErrorMessage(error),
            });
          }
        },

        async markAllRead(): Promise<void> {
          const previousItems = store.items();
          const previousLatest = store.latestItems();
          const requestGeneration = sessionGeneration;
          const previousUnreadCount = store.unreadCount();
          const markRead = (list: readonly Notification[]): readonly Notification[] =>
            list.map(n => ({ ...n, read: true }));
          patchState(store, {
            items: markRead(previousItems),
            latestItems: markRead(previousLatest),
            unreadCount: 0,
          });
          try {
            await firstValueFrom(notificationsService.markAllRead());
          } catch (error) {
            if (requestGeneration !== sessionGeneration) return;
            patchState(store, {
              items: previousItems,
              latestItems: previousLatest,
              unreadCount: previousUnreadCount,
              error: toErrorMessage(error),
            });
          }
        },
      };
    }
  )
);
