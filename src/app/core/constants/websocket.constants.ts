import { environment } from '../../../environments/environment';

export const WEBSOCKET_ROUTES = {
  API_PREFIX: '/ws/messages',
  CONVERSATIONS_TOPIC: '/topic/conversations/',
  NOTIFICATIONS_ENDPOINT: '/ws/notifications',
  NOTIFICATIONS_QUEUE: '/user/queue/notifications',
};

export const conversationTopic = (conversationId: string): string =>
  `${WEBSOCKET_ROUTES.CONVERSATIONS_TOPIC}${conversationId}`;

const currentWsBase = (): string => {
  if (typeof window !== 'undefined' && window.location?.host) {
    const scheme = window.location.protocol === 'https:' ? 'wss' : 'ws';
    return `${scheme}://${window.location.host}`;
  }
  return environment.wsUrl;
};

export const buildWebSocketUrl = (
  path: string,
  search = '',
  wsBase: string = currentWsBase()
): string => `${wsBase}${path}${search}`;
