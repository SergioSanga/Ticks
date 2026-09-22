import { Injectable } from '@angular/core';
import { Client, IMessage, StompSubscription } from '@stomp/stompjs';
import { environment } from '../../../environments/environment';
import { WEBSOCKET_ROUTES } from '../constants';

@Injectable({
  providedIn: 'root',
})
export class WebSocketService {
  private client: Client;
  private pending = new Set<() => void>();

  constructor() {
    this.client = new Client({
      brokerURL: this.brokerUrl(''),
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
    });

    this.client.onConnect = () => {
      const pending = Array.from(this.pending);
      this.pending.clear();
      pending.forEach(subscribe => subscribe());
    };
  }

  private brokerUrl(token: string): string {
    const query = token ? `?token=${encodeURIComponent(token)}` : '';
    return `${environment.wsUrl}${WEBSOCKET_ROUTES.API_PREFIX}${query}`;
  }

  connect(token: string): void {
    // The backend authenticates the WebSocket at two layers, each reading the
    // token from a different place: the HTTP handshake from the URL query and
    // the STOMP CONNECT frame from an Authorization header. Keep both in sync.
    this.client.connectHeaders = { Authorization: `Bearer ${token}` };
    this.client.brokerURL = this.brokerUrl(token);
    if (!this.client.active) {
      this.client.activate();
    }
  }

  disconnect(): void {
    this.pending.clear();
    void this.client.deactivate();
  }

  subscribe<T>(topic: string, onMessage: (payload: T) => void): () => void {
    let subscription: StompSubscription | undefined;

    const doSubscribe = (): void => {
      subscription = this.client.subscribe(topic, (frame: IMessage) => {
        if (!frame.body) {
          return;
        }
        const payload = JSON.parse(frame.body) as T;
        onMessage(payload);
      });
    };

    if (this.client.connected) {
      doSubscribe();
    } else {
      this.pending.add(doSubscribe);
    }

    return () => {
      this.pending.delete(doSubscribe);
      subscription?.unsubscribe();
    };
  }

  publish<T>(destination: string, body?: T): void {
    if (!this.client.connected) {
      return;
    }
    this.client.publish({
      destination,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  }

  get isConnected(): boolean {
    return this.client.connected;
  }
}
