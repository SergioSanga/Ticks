import { Router } from '@angular/router';
import { Notification, NotificationType } from '../models/notification.model';
import { FULL_ROUTES } from '../../../core/constants';

const WORKSPACE_LIST_TITLE_KEYS: ReadonlySet<string> = new Set([
  'notification.welcome.title',
  'notification.workspaceJoined.title',
  'notification.workspaceRemoved.title',
  'notification.calendarInvite.title',
]);

const ACCOUNT_DELETED_TITLE_KEY = 'notification.accountDeleted.title';

export function navigateToNotification(router: Router, notification: Notification): void {
  if (notification.titleKey === ACCOUNT_DELETED_TITLE_KEY) {
    return;
  }

  if (notification.titleKey && WORKSPACE_LIST_TITLE_KEYS.has(notification.titleKey)) {
    void router.navigate([FULL_ROUTES.WORKSPACE_LIST]);
    return;
  }

  if (notification.type === NotificationType.Profile) {
    void router.navigate([FULL_ROUTES.PROFILE]);
    return;
  }

  if (
    notification.type === NotificationType.Task ||
    notification.type === NotificationType.TaskUpdate
  ) {
    void router.navigate([FULL_ROUTES.TASKS]);
    return;
  }

  if (
    (notification.type === NotificationType.Reply ||
      notification.type === NotificationType.Pinned) &&
    notification.threadId
  ) {
    const queryParams: Record<string, string> = {
      threadId: notification.threadId,
    };
    if (notification.workspaceId) queryParams['workspaceId'] = notification.workspaceId;
    if (notification.replyId) queryParams['replyId'] = notification.replyId;
    if (notification.channel) {
      queryParams['channelId'] = notification.channel;
    } else if (notification.conversationId) {
      queryParams['conversationId'] = notification.conversationId;
    }
    void router.navigate([FULL_ROUTES.MESSAGES], { queryParams });
    return;
  }

  if (notification.type === NotificationType.Dm && notification.conversationId) {
    const queryParams: Record<string, string> = {
      conversationId: notification.conversationId,
    };
    if (notification.linkId) {
      queryParams['messageId'] = notification.linkId;
    }
    void router.navigate([FULL_ROUTES.MESSAGES], { queryParams });
    return;
  }

  const channelId = notification.channel ?? notification.conversationId;
  if (channelId) {
    const queryParams: Record<string, string> = { channelId };
    if (notification.linkType === 'MESSAGE' && notification.linkId) {
      queryParams['messageId'] = notification.linkId;
    }
    void router.navigate([FULL_ROUTES.MESSAGES], { queryParams });
    return;
  }

  void router.navigate([FULL_ROUTES.MESSAGES]);
}
