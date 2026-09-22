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
