import { environment } from '../../../environments/environment';

export const WEBSOCKET_ROUTES = {
  API_PREFIX: '/ws/messages',
  APP_PREFIX: '/app',
  CONVERSATIONS_TOPIC: '/topic/conversations/',
  NOTIFICATIONS_ENDPOINT: '/ws/notifications',
  NOTIFICATIONS_QUEUE: '/user/queue/notifications',
};

export const conversationTopic = (conversationId: string): string =>
  `${WEBSOCKET_ROUTES.CONVERSATIONS_TOPIC}${conversationId}`;

export const typingStartTopic = (channelId: string): string =>
  `${WEBSOCKET_ROUTES.APP_PREFIX}/channels/${channelId}/typing/start`;

export const typingStopTopic = (channelId: string): string =>
  `${WEBSOCKET_ROUTES.APP_PREFIX}/channels/${channelId}/typing/stop`;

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
