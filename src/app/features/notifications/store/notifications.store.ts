import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';
import { firstValueFrom } from 'rxjs';
import { NotificationType } from '../models/notification.model';
import { AvatarColor } from '../../workspace/models/chat-view.model';
import {
  Notification,
  NotificationFilter,
  NotificationGroup,
  NotificationCounts,
} from '../models/notification.model';
import { NotificationsService } from '../services/notifications.service';

export interface NotificationsState {
  readonly items: readonly Notification[];
  readonly activeFilter: NotificationFilter;
  readonly searchQuery: string;
  readonly isLoading: boolean;
  readonly error: string | null;
}

const MOCK_NOTIFICATIONS: readonly Notification[] = [
  {
    id: 'n1',
    type: NotificationType.Mention,
    user: { name: 'Ana García', initials: 'AG', color: AvatarColor.Blurple },
    channel: 'diseño-ui',
    preview: 'Hey @Pablo, ¿puedes revisar el PR?',
    createdAt: new Date().toISOString(),
    read: false,
  },
  {
    id: 'n2',
    type: NotificationType.Reaction,
    user: { name: 'Carlos M.', initials: 'CM', color: AvatarColor.Green },
    emoji: '🔥',
    message: 'Perfecto! Ya terminé el módulo',
    createdAt: new Date(Date.now() - 1000 * 60 * 23).toISOString(),
    read: false,
  },
  {
    id: 'n3',
    type: NotificationType.Task,
    user: { name: 'Ana García', initials: 'AG', color: AvatarColor.Blurple },
    task: 'Revisar wireframes del dashboard',
    action: 'te asignó',
    createdAt: new Date(Date.now() - 1000 * 60 * 60).toISOString(),
    read: false,
  },
  {
    id: 'n4',
    type: NotificationType.Reply,
    user: { name: 'Lucía R.', initials: 'LR', color: AvatarColor.Amber },
    channel: 'general',
    preview: 'De acuerdo, lo reviso mañana',
    createdAt: new Date(Date.now() - 1000 * 60 * 120).toISOString(),
    read: false,
  },
  {
    id: 'n5',
    type: NotificationType.Mention,
    user: { name: 'Carlos M.', initials: 'CM', color: AvatarColor.Green },
    channel: 'desarrollo',
    preview: '@Pablo el PR está listo',
    createdAt: new Date(Date.now() - 1000 * 3600 * 24).toISOString(),
    read: false,
  },
  {
    id: 'n6',
    type: NotificationType.TaskUpdate,
    user: { name: 'Ana García', initials: 'AG', color: AvatarColor.Blurple },
    task: 'Implementar componente Input',
    status: 'En revisión',
    createdAt: new Date(Date.now() - 1000 * 3600 * 24 - 1000 * 60 * 30).toISOString(),
    read: false,
  },
  {
    id: 'n7',
    type: NotificationType.Dm,
    user: { name: 'Lucía R.', initials: 'LR', color: AvatarColor.Amber },
    preview: 'Hola! Tenés los logs del deploy?',
    createdAt: new Date(Date.now() - 1000 * 3600 * 24 - 1000 * 60 * 60).toISOString(),
    read: false,
  },
  {
    id: 'n8',
    type: NotificationType.Reaction,
    user: { name: 'Ana García', initials: 'AG', color: AvatarColor.Blurple },
    emoji: '👏',
    message: 'Se ven increíbles los cambios',
    createdAt: new Date(Date.now() - 1000 * 3600 * 24 - 1000 * 60 * 120).toISOString(),
    read: false,
  },
  {
    id: 'n9',
    type: NotificationType.ChannelInvite,
    user: { name: 'Carlos M.', initials: 'CM', color: AvatarColor.Green },
    channel: 'backend',
    createdAt: new Date(Date.now() - 1000 * 3600 * 24 * 3).toISOString(),
    read: true,
  },
  {
    id: 'n10',
    type: NotificationType.Task,
    user: { name: 'Mauro P.', initials: 'MP', color: AvatarColor.Red },
    task: 'Migración a Postgres 16',
    action: 'completó',
    createdAt: new Date(Date.now() - 1000 * 3600 * 24 * 3 - 1000 * 60 * 30).toISOString(),
    read: true,
  },
];

const initialNotificationsState: NotificationsState = {
  items: MOCK_NOTIFICATIONS,
  activeFilter: NotificationFilter.All,
  searchQuery: '',
  isLoading: false,
  error: null,
};

export const NotificationsStore = signalStore(
  { providedIn: 'root' },
  withState(initialNotificationsState),
  withComputed(store => ({
    filteredItems: computed(() => {
      const items = store.items();
      const filter = store.activeFilter();
      const searchQuery = store.searchQuery().toLowerCase();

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
        filtered = filtered.filter(
          n =>
            n.user.name.toLowerCase().includes(searchQuery) ||
            n.preview?.toLowerCase().includes(searchQuery) ||
            n.channel?.toLowerCase().includes(searchQuery) ||
            n.task?.toLowerCase().includes(searchQuery)
        );
      }

      return filtered;
    }),
    groupedItems: computed(() => {
      const items = store.items();
      const filter = store.activeFilter();
      const searchQuery = store.searchQuery().toLowerCase();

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
        filtered = filtered.filter(
          n =>
            n.user.name.toLowerCase().includes(searchQuery) ||
            n.preview?.toLowerCase().includes(searchQuery) ||
            n.channel?.toLowerCase().includes(searchQuery) ||
            n.task?.toLowerCase().includes(searchQuery)
        );
      }

      const now = new Date();
      const yesterday = new Date(now);
      yesterday.setDate(yesterday.getDate() - 1);
      const weekStart = new Date(now);
      weekStart.setDate(weekStart.getDate() - weekStart.getDay());

      const groups: Record<NotificationGroup, Notification[]> = {
        [NotificationGroup.Today]: [],
        [NotificationGroup.Yesterday]: [],
        [NotificationGroup.ThisWeek]: [],
      };

      for (const item of filtered) {
        const date = new Date(item.createdAt);
        if (date >= now) {
          groups[NotificationGroup.Today].push(item);
        } else if (date >= yesterday) {
          groups[NotificationGroup.Yesterday].push(item);
        } else if (date >= weekStart) {
          groups[NotificationGroup.ThisWeek].push(item);
        }
      }

      return [
        { label: 'Hoy', id: NotificationGroup.Today, items: groups[NotificationGroup.Today] },
        {
          label: 'Ayer',
          id: NotificationGroup.Yesterday,
          items: groups[NotificationGroup.Yesterday],
        },
        {
          label: 'Esta semana',
          id: NotificationGroup.ThisWeek,
          items: groups[NotificationGroup.ThisWeek],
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
    unreadCount: computed(() => {
      const items = store.items();
      return items.filter(n => !n.read).length;
    }),
  })),
  withMethods((store, notificationsService = inject(NotificationsService)) => ({
    async loadNotifications(): Promise<void> {
      patchState(store, { isLoading: true, error: null });
      try {
        const items = await firstValueFrom(notificationsService.getNotifications());
        patchState(store, { items, isLoading: false });
      } catch (error) {
        patchState(store, { error: String(error), isLoading: false });
      }
    },

    setFilter(filter: NotificationFilter): void {
      patchState(store, { activeFilter: filter });
    },

    setSearchQuery(query: string): void {
      patchState(store, { searchQuery: query });
    },

    async markAsRead(id: string): Promise<void> {
      patchState(store, {
        items: store.items().map(n => (n.id === id ? { ...n, read: true } : n)),
      });
      await firstValueFrom(notificationsService.markAsRead(id));
    },

    async markAllRead(): Promise<void> {
      patchState(store, {
        items: store.items().map(n => ({ ...n, read: true })),
      });
      await firstValueFrom(notificationsService.markAllRead());
    },
  }))
);
