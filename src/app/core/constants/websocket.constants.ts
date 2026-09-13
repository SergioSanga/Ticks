export const WEBSOCKET_ROUTES = {
  API_PREFIX: '/ws/messages',
  CONVERSATIONS_TOPIC: '/topic/conversations/',
  NOTIFICATIONS_ENDPOINT: '/ws/notifications',
  NOTIFICATIONS_QUEUE: '/user/queue/notifications',
};

export const conversationTopic = (conversationId: string): string =>
  `${WEBSOCKET_ROUTES.CONVERSATIONS_TOPIC}${conversationId}`;
