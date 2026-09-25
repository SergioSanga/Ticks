import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { of, Subject, throwError } from 'rxjs';
import { ChannelsService } from '../../channels/services/channels.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import {
  BackendNotificationDto,
  NotificationFilter,
  NotificationPage,
  mapBackendNotification,
} from '../models/notification.model';
import { NotificationsService } from '../services/notifications.service';
import { NotificationSoundService } from '../services/notification-sound.service';
import { NotificationsStore } from './notifications.store';

const dto = (id: string, createdAt: string, read = false): BackendNotificationDto => ({
  id,
  userId: 'user-1',
  workspaceId: 'workspace-1',
  type: 'MENTION',
  title: `Notification ${id}`,
  message: null,
  titleKey: null,
  linkType: null,
  linkId: null,
  conversationId: null,
  actorUserId: null,
  read,
  readAt: null,
  createdAt,
  updatedAt: createdAt,
});

const page = (
  items: BackendNotificationDto[],
  totalElements = items.length,
  number = 0,
  totalPages = Math.ceil(totalElements / 50) || 1
) => ({
  items: items.map(mapBackendNotification),
  page: {
    content: items,
    totalElements,
    totalPages,
    number,
    size: 50,
    last: number === totalPages - 1,
  } satisfies NotificationPage,
});

describe('NotificationsStore', () => {
  let store: InstanceType<typeof NotificationsStore>;
  const service = {
    getNotifications: jest.fn(),
    getUnreadCount: jest.fn(),
    markAsRead: jest.fn(),
    markAllRead: jest.fn(),
  };
  const sound = { play: jest.fn() };

  beforeEach(() => {
    jest.clearAllMocks();
    TestBed.configureTestingModule({
      providers: [
        { provide: NotificationsService, useValue: service },
        { provide: NotificationSoundService, useValue: sound },
        { provide: ChannelsService, useValue: { getWorkspaceMembers: jest.fn() } },
        {
          provide: WorkspaceStore,
          useValue: { selectedWorkspace: signal({ id: 'workspace-1' }), loadWorkspaces: jest.fn() },
        },
      ],
    });
    store = TestBed.inject(NotificationsStore);
  });

  it('resolves the actor name for a realtime notification', async () => {
    (TestBed.inject(ChannelsService).getWorkspaceMembers as jest.Mock).mockReturnValue(
      of([
        {
          id: 'member-2',
          userId: 'user-2',
          username: 'alice',
          name: 'Alice',
          roleName: 'MEMBER',
          createdAt: '2026-01-01T00:00:00Z',
          isActive: true,
        },
      ])
    );

    const notification = {
      ...dto('mention', '2026-09-11T12:00:00Z'),
      actorUserId: 'user-2',
    };
    await store.receiveNotification(notification);
    const item = store.items().find(n => n.id === 'mention');

    expect(TestBed.inject(ChannelsService).getWorkspaceMembers).toHaveBeenCalledWith('workspace-1');
    expect(item?.user).toEqual({
      name: 'Alice',
      initials: 'A',
      color: expect.any(String),
    });
  });

  it('prepends newest notifications, deduplicates, and updates counts only once', () => {
    store.receiveNotification(dto('older', '2026-09-11T10:00:00Z'));
    store.receiveNotification(dto('newer', '2026-09-11T12:00:00Z'));
    store.receiveNotification(dto('newer', '2026-09-11T12:00:00Z'));

    expect(store.items().map(item => item.id)).toEqual(['newer', 'older']);
    expect(store.unreadCount()).toBe(2);
    expect(store.totalElements()).toBe(2);
  });

  it('plays the notification sound only for genuinely new notifications', () => {
    store.receiveNotification(dto('first', '2026-09-11T10:00:00Z'));
    store.receiveNotification(dto('first', '2026-09-11T10:00:00Z'));

    expect(sound.play).toHaveBeenCalledTimes(1);
  });

  it('preserves a realtime notification that arrives while page zero is loading', async () => {
    const response = new Subject<ReturnType<typeof page>>();
    service.getNotifications.mockReturnValue(response);
    const loading = store.loadNotifications();

    store.receiveNotification(dto('realtime', '2026-09-11T12:00:00Z'));
    response.next(page([dto('rest', '2026-09-11T10:00:00Z')], 1));
    response.complete();
    await loading;

    expect(store.items().map(item => item.id)).toEqual(['realtime', 'rest']);
    expect(store.totalElements()).toBe(2);
  });

  it('guards concurrent first-page and unread-count requests', async () => {
    const notifications = new Subject<ReturnType<typeof page>>();
    const unreadCount = new Subject<number>();
    service.getNotifications.mockReturnValue(notifications);
    service.getUnreadCount.mockReturnValue(unreadCount);

    const firstPage = store.loadNotifications();
    void store.loadNotifications();
    const firstCount = store.loadUnreadCount(true);
    void store.loadUnreadCount(true);
    expect(service.getNotifications).toHaveBeenCalledTimes(1);
    expect(service.getUnreadCount).toHaveBeenCalledTimes(1);

    notifications.next(page([]));
    notifications.complete();
    unreadCount.next(7);
    unreadCount.complete();
    await Promise.all([firstPage, firstCount]);
    expect(store.unreadCount()).toBe(7);
  });

  it('fetches every server page until the last one', async () => {
    service.getNotifications
      .mockReturnValueOnce(of(page([dto('a', '2026-09-11T12:00:00Z')], 30, 0, 2)))
      .mockReturnValueOnce(
        of(page([dto('b', '2026-09-11T11:00:00Z'), dto('c', '2026-09-11T10:00:00Z')], 30, 1, 2))
      );

    await store.loadNotifications();

    expect(service.getNotifications).toHaveBeenCalledTimes(2);
    expect(store.items().map(item => item.id)).toEqual(['a', 'b', 'c']);
    expect(store.totalElements()).toBe(3);
    expect(store.totalPages()).toBe(1);
  });

  it('paginates the filtered list client-side', async () => {
    const many = Array.from({ length: 25 }, (_, i) => dto(`n${i}`, '2026-09-11T10:00:00Z'));
    service.getNotifications.mockReturnValue(of(page(many, 25, 0, 1)));

    await store.loadNotifications();

    expect(store.totalElements()).toBe(25);
    expect(store.totalPages()).toBe(2);
    expect(store.currentPage()).toBe(0);
    expect(store.paginatedItems()).toHaveLength(20);
    expect(store.groupedItems().reduce((sum, group) => sum + group.items.length, 0)).toBe(20);
    expect(store.hasNextPage()).toBe(true);
    expect(store.hasPreviousPage()).toBe(false);

    store.setPage(1);

    expect(store.currentPage()).toBe(1);
    expect(store.paginatedItems()).toHaveLength(5);
    expect(store.hasNextPage()).toBe(false);
    expect(store.hasPreviousPage()).toBe(true);
  });

  it('shows filtered results from the first page, resetting filter and search changes', async () => {
    const many = Array.from({ length: 25 }, (_, i) => dto(`n${i}`, '2026-09-11T10:00:00Z'));
    service.getNotifications.mockReturnValue(of(page(many, 25, 0, 1)));
    await store.loadNotifications();

    store.setPage(1);
    expect(store.currentPage()).toBe(1);

    store.setFilter(NotificationFilter.Unread);
    expect(store.currentPage()).toBe(0);
    expect(store.totalElements()).toBe(25);

    store.setPage(1);
    store.setSearchQuery('notification n3');
    expect(store.currentPage()).toBe(0);
    expect(store.totalElements()).toBe(1);
    expect(store.paginatedItems().map(item => item.id)).toEqual(['n3']);
  });

  it('does not mark missing or read items and restores authoritative count on rollback', async () => {
    service.getUnreadCount.mockReturnValue(of(9));
    await store.loadUnreadCount(true);
    store.receiveNotification(dto('unread', '2026-09-11T12:00:00Z'));
    store.receiveNotification(dto('read', '2026-09-11T11:00:00Z', true));
    service.markAsRead.mockReturnValue(throwError(() => new Error('failed')));

    await store.markAsRead('missing');
    await store.markAsRead('read');
    expect(service.markAsRead).not.toHaveBeenCalled();

    await store.markAsRead('unread');
    expect(store.unreadCount()).toBe(10);
    expect(store.items().find(item => item.id === 'unread')?.read).toBe(false);
  });

  it('resets all notification state', () => {
    store.receiveNotification(dto('notification', '2026-09-11T12:00:00Z'));
    store.reset();
    expect(store.items()).toEqual([]);
    expect(store.unreadCount()).toBeNull();
    expect(store.totalElements()).toBe(0);
  });

  it('ignores requests completed after the notification session is reset', async () => {
    const notifications = new Subject<ReturnType<typeof page>>();
    const unreadCount = new Subject<number>();
    service.getNotifications.mockReturnValue(notifications);
    service.getUnreadCount.mockReturnValue(unreadCount);

    const loadingNotifications = store.loadNotifications();
    const loadingCount = store.loadUnreadCount(true);
    store.reset();
    notifications.next(page([dto('previous-user', '2026-09-11T12:00:00Z')]));
    notifications.complete();
    unreadCount.next(4);
    unreadCount.complete();
    await Promise.all([loadingNotifications, loadingCount]);

    expect(store.items()).toEqual([]);
    expect(store.unreadCount()).toBeNull();
  });
});
