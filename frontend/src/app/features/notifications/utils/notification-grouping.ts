import { Notification, NotificationCluster, NotificationType } from '../models/notification.model';

export function getClusterKey(notification: Notification): string {
  switch (notification.type) {
    case NotificationType.Dm:
      return notification.conversationId
        ? `dm:${notification.conversationId}`
        : `id:${notification.id}`;
    case NotificationType.Reply:
      if (notification.threadId) return `thread:${notification.threadId}`;
      return notification.conversationId
        ? `conv:${notification.conversationId}`
        : `id:${notification.id}`;
    case NotificationType.Mention:
      return notification.conversationId
        ? `mention:${notification.conversationId}`
        : `id:${notification.id}`;
    default:
      return `id:${notification.id}`;
  }
}

export function clusterNotifications(
  items: readonly Notification[]
): readonly NotificationCluster[] {
  const order: string[] = [];
  const membersByKey = new Map<string, Notification[]>();

  for (const item of items) {
    const key = getClusterKey(item);
    let members = membersByKey.get(key);
    if (!members) {
      members = [];
      membersByKey.set(key, members);
      order.push(key);
    }
    members.push(item);
  }

  return order.map(key => {
    const members = membersByKey.get(key) ?? [];
    return {
      key,
      items: members,
      unreadCount: members.filter(item => !item.read).length,
    };
  });
}
