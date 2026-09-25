import { TestBed } from '@angular/core/testing';
import { signal } from '@angular/core';
import { of, Subject, throwError } from 'rxjs';
import { ChannelsService } from '../../channels/services/channels.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import {
  BackendNotificationDto,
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

  it('navigates between pages, replacing items and tracking nearby pages', async () => {
    const pageZero = page(
      [dto('zero', '2026-09-11T12:00:00Z'), dto('one', '2026-09-11T11:00:00Z')],
      8,
      0,
      4
    );
    const pageOne = page([dto('two', '2026-09-11T10:00:00Z')], 8, 1, 4);
    service.getNotifications.mockReturnValueOnce(of(pageZero)).mockReturnValueOnce(of(pageOne));

    await store.loadNotifications();
    expect(store.items().map(item => item.id)).toEqual(['zero', 'one']);
    expect(store.currentPage()).toBe(0);
    expect(store.hasNextPage()).toBe(true);
    expect(store.hasPreviousPage()).toBe(false);

    await store.goToPage(1);
    expect(service.getNotifications).toHaveBeenCalledWith(1);
    expect(store.items().map(item => item.id)).toEqual(['two']);
    expect(store.currentPage()).toBe(1);
    expect(store.hasNextPage()).toBe(true);
    expect(store.hasPreviousPage()).toBe(true);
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
