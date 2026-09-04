import { Router } from '@angular/router';
import { Notification, NotificationType } from '../models/notification.model';
import { FULL_ROUTES } from '../../../core/constants';

export function navigateToNotification(router: Router, notification: Notification): void {
  if (
    notification.type === NotificationType.Task ||
    notification.type === NotificationType.TaskUpdate
  ) {
    void router.navigate([FULL_ROUTES.TASKS]);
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
