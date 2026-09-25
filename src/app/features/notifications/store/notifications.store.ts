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
import { NotificationSoundService } from '../services/notification-sound.service';
import { ChannelsService, WorkspaceMemberDto } from '../../channels/services/channels.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { toErrorMessage } from '../../channels/utils/api-error.util';
import { TextUtils, assignColor } from '../../../utils';

export const RECENT_ITEMS_LIMIT = 10;

export interface NotificationsState {
  readonly items: readonly Notification[];
  readonly latestItems: readonly Notification[];
  readonly activeFilter: NotificationFilter;
  readonly searchQuery: string;
  readonly isLoading: boolean;
  readonly isLoadingRecent: boolean;
  readonly error: string | null;
  readonly unreadCount: number | null;
  readonly currentPage: number;
  readonly totalPages: number;
  readonly totalElements: number;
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
  latestItems: [],
  activeFilter: NotificationFilter.All,
  searchQuery: '',
  isLoading: false,
  isLoadingRecent: false,
  error: null,
  unreadCount: null,
  currentPage: 0,
  totalPages: 0,
  totalElements: 0,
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
    hasNextPage: computed(() => store.currentPage() < store.totalPages() - 1),
    hasPreviousPage: computed(() => store.currentPage() > 0),
  })),
  withMethods(
    (
      store,
      notificationsService = inject(NotificationsService),
      channelsService = inject(ChannelsService),
      workspaceStore = inject(WorkspaceStore),
      notificationSound = inject(NotificationSoundService)
    ) => {
      let isLoadingPage = false;
      let isLoadingRecent = false;
      let isLoadingUnreadCount = false;
      let sessionGeneration = 0;

      const goToPage = async (page: number): Promise<void> => {
        if (isLoadingPage) return;
        if (page < 0) return;
        const knownTotalPages = store.totalPages();
        if (knownTotalPages > 0 && page >= knownTotalPages) return;
        isLoadingPage = true;
        const requestGeneration = sessionGeneration;
        const idsAtStart = new Set(store.items().map(item => item.id));
        patchState(store, { isLoading: true, error: null });
        try {
          if (!workspaceStore.selectedWorkspace()) {
            await workspaceStore.loadWorkspaces();
          }
          const result = await firstValueFrom(notificationsService.getNotifications(page));
          const enriched = await resolveActors(result.items, channelsService, workspaceStore);
          if (requestGeneration !== sessionGeneration) return;
          const concurrent =
            page === 0
              ? store.items().filter(item => !idsAtStart.has(item.id))
              : ([] as readonly Notification[]);
          const fetchedIds = new Set(result.items.map(item => item.id));
          const extrasFromRealtime = concurrent.filter(item => !fetchedIds.has(item.id)).length;
          patchState(store, {
            items: mergeById(concurrent, enriched),
            isLoading: false,
            currentPage: result.page.number,
            totalPages: result.page.totalPages,
            totalElements: result.page.totalElements + extrasFromRealtime,
          });
        } catch (error) {
          if (requestGeneration !== sessionGeneration) return;
          patchState(store, { error: toErrorMessage(error), isLoading: false });
        } finally {
          if (requestGeneration === sessionGeneration) isLoadingPage = false;
        }
      };

      return {
        async loadNotifications(): Promise<void> {
          await goToPage(0);
        },

        goToPage,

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
          const onFirstPage = store.currentPage() === 0;
          patchState(store, {
            items: onFirstPage ? mergeById([notification], store.items()) : store.items(),
            latestItems: mergeLatest([notification, ...store.latestItems()]),
            unreadCount: notification.read ? store.unreadCount() : (store.unreadCount() ?? 0) + 1,
            totalElements: store.totalElements() + 1,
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
          isLoadingPage = false;
          isLoadingRecent = false;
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
