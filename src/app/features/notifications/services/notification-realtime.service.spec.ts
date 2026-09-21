import { TestBed } from '@angular/core/testing';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import { BehaviorSubject } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { WEBSOCKET_ROUTES } from '../../../core/constants';
import { AuthService } from '../../auth/services/auth.service';
import { BackendNotificationDto } from '../models/notification.model';
import { NotificationsStore } from '../store/notifications.store';
import {
  NOTIFICATION_STOMP_CLIENT_FACTORY,
  NotificationRealtimeService,
} from './notification-realtime.service';

const notification = (id: string): BackendNotificationDto => ({
  id,
  userId: 'user-1',
  workspaceId: 'workspace-1',
  type: 'MENTION',
  title: 'Alice mentioned you',
  message: null,
  titleKey: null,
  linkType: 'MESSAGE',
  linkId: 'message-1',
  conversationId: 'conversation-1',
  actorUserId: 'user-2',
  read: false,
  readAt: null,
  createdAt: '2026-09-11T12:00:00Z',
  updatedAt: '2026-09-11T12:00:00Z',
});

describe('NotificationRealtimeService', () => {
  let tokens: BehaviorSubject<string | null>;
  let client: Client;
  let messageHandler: ((frame: IMessage) => void) | undefined;
  const subscription = { unsubscribe: jest.fn() } as unknown as StompSubscription;
  const store = {
    receiveNotification: jest.fn(),
    loadUnreadCount: jest.fn(),
    reset: jest.fn(),
  };

  beforeEach(() => {
    jest.clearAllMocks();
    tokens = new BehaviorSubject<string | null>('stored-token');
    client = {
      active: false,
      connected: false,
      activate: jest.fn(function (this: Client) {
        this.active = true;
      }),
      deactivate: jest.fn(async function (this: Client) {
        this.active = false;
      }),
      subscribe: jest.fn((_destination: string, handler: (frame: IMessage) => void) => {
        messageHandler = handler;
        return subscription;
      }),
    } as unknown as Client;
    TestBed.configureTestingModule({
      providers: [
        { provide: AuthService, useValue: { accessTokenChanges: tokens.asObservable() } },
        { provide: NotificationsStore, useValue: store },
        { provide: NOTIFICATION_STOMP_CLIENT_FACTORY, useValue: () => client },
      ],
    });
  });

  it('does not connect an unvalidated stored token and connects a later login', async () => {
    const service = TestBed.inject(NotificationRealtimeService);
    service.start(false);
    expect(client.activate).not.toHaveBeenCalled();

    tokens.next('login token');
    await Promise.resolve();

    expect(client.brokerURL).toBe(
      `${environment.wsUrl}${WEBSOCKET_ROUTES.NOTIFICATIONS_ENDPOINT}?token=login%20token`
    );
    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer login token' });
    expect(client.activate).toHaveBeenCalledTimes(1);
  });

  it('keeps one subscription, refreshes the count, and ignores malformed frames', () => {
    const service = TestBed.inject(NotificationRealtimeService);
    service.start(true);

    client.onConnect?.({} as never);
    client.onConnect?.({} as never);

    expect(subscription.unsubscribe).toHaveBeenCalledTimes(1);
    expect(client.subscribe).toHaveBeenLastCalledWith(
      WEBSOCKET_ROUTES.NOTIFICATIONS_QUEUE,
      expect.any(Function)
    );
    expect(store.loadUnreadCount).toHaveBeenCalledTimes(2);
    expect(store.loadUnreadCount).toHaveBeenCalledWith(true);

    expect(() => messageHandler?.({ body: '' } as IMessage)).not.toThrow();
    expect(() => messageHandler?.({ body: '{bad json' } as IMessage)).not.toThrow();
    messageHandler?.({ body: JSON.stringify(notification('notification-1')) } as IMessage);
    expect(store.receiveNotification).toHaveBeenCalledWith(notification('notification-1'));
  });

  it('reconnects with a refreshed token and disconnects and resets on logout', async () => {
    const service = TestBed.inject(NotificationRealtimeService);
    service.start(true);
    tokens.next('refreshed-token');
    await Promise.resolve();

    expect(client.deactivate).toHaveBeenCalledTimes(1);
    expect(client.connectHeaders).toEqual({ Authorization: 'Bearer refreshed-token' });
    expect(client.activate).toHaveBeenCalledTimes(2);

    tokens.next(null);
    await Promise.resolve();
    expect(client.deactivate).toHaveBeenCalledTimes(2);
    expect(store.reset).toHaveBeenCalledTimes(1);
  });
});
