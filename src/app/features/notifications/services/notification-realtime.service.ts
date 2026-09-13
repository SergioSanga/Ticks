import { Injectable, InjectionToken, inject } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import { Subscription } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { WEBSOCKET_ROUTES } from '../../../core/constants';
import { AuthService } from '../../auth/services/auth.service';
import { BackendNotificationDto } from '../models/notification.model';
import { NotificationsStore } from '../store/notifications.store';

export const NOTIFICATION_STOMP_CLIENT_FACTORY = new InjectionToken<() => Client>(
  'NOTIFICATION_STOMP_CLIENT_FACTORY',
  {
    providedIn: 'root',
    factory: () => () => new Client(),
  }
);

@Injectable({ providedIn: 'root' })
export class NotificationRealtimeService {
  private readonly authService = inject(AuthService);
  private readonly store = inject(NotificationsStore);
  private readonly client = inject(NOTIFICATION_STOMP_CLIENT_FACTORY)();
  private tokenSubscription?: Subscription;
  private notificationSubscription?: StompSubscription;
  private activeToken: string | null = null;

  constructor() {
    this.client.reconnectDelay = 5000;
    this.client.heartbeatIncoming = 10000;
    this.client.heartbeatOutgoing = 10000;
    this.client.onConnect = () => this.subscribe();
  }

  start(hydratedSessionIsValid: boolean): void {
    if (this.tokenSubscription) return;
    let initialEmission = true;
    this.tokenSubscription = this.authService.accessTokenChanges.subscribe(token => {
      if (initialEmission) {
        initialEmission = false;
        if (!hydratedSessionIsValid) return;
      }
      void this.useToken(token);
    });
  }

  private async useToken(token: string | null): Promise<void> {
    if (token === this.activeToken && (token === null || this.client.active)) return;
    this.activeToken = token;
    this.notificationSubscription?.unsubscribe();
    this.notificationSubscription = undefined;
    if (this.client.active) await this.client.deactivate();
    if (token !== this.activeToken) return;
    if (!token) {
      this.store.reset();
      return;
    }
    this.client.brokerURL = `${environment.wsUrl}${WEBSOCKET_ROUTES.NOTIFICATIONS_ENDPOINT}?token=${encodeURIComponent(token)}`;
    this.client.connectHeaders = { Authorization: `Bearer ${token}` };
    this.client.activate();
  }

  private subscribe(): void {
    if (!this.activeToken) return;
    this.notificationSubscription?.unsubscribe();
    this.notificationSubscription = this.client.subscribe(
      WEBSOCKET_ROUTES.NOTIFICATIONS_QUEUE,
      frame => this.receive(frame)
    );
    void this.store.loadUnreadCount(true);
  }

  private receive(frame: IMessage): void {
    if (!frame.body) return;
    try {
      void this.store.receiveNotification(JSON.parse(frame.body) as BackendNotificationDto);
    } catch {
      return;
    }
  }
}
