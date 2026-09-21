export const WEBSOCKET_ROUTES = {
  API_PREFIX: '/ws/messages',
  CONVERSATIONS_TOPIC: '/topic/conversations/',
  WORKSPACES_TOPIC: '/topic/workspaces/',
  NOTIFICATIONS_ENDPOINT: '/ws/notifications',
  NOTIFICATIONS_QUEUE: '/user/queue/notifications',
};

export const conversationTopic = (conversationId: string): string =>
  `${WEBSOCKET_ROUTES.CONVERSATIONS_TOPIC}${conversationId}`;

export const workspaceTopic = (workspaceId: string): string =>
  `${WEBSOCKET_ROUTES.WORKSPACES_TOPIC}${workspaceId}`;
