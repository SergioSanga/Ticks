import { Router } from '@angular/router';
import { Notification, NotificationType } from '../models/notification.model';
import { navigateToNotification } from './notification-navigation';

describe('navigateToNotification', () => {
  let router: { navigate: jest.Mock };

  const base: Notification = {
    id: 'n1',
    type: NotificationType.Mention,
    user: { name: 'Ana', initials: 'A', color: 'Blurple' as never },
    title: 'Te mencionó',
    createdAt: new Date().toISOString(),
    read: false,
  };

  beforeEach(() => {
    router = { navigate: jest.fn().mockResolvedValue(true) };
  });

  it('navigates to the profile for profile updates', () => {
    navigateToNotification(router as unknown as Router, {
      ...base,
      type: NotificationType.Profile,
    });

    expect(router.navigate).toHaveBeenCalledWith(['/profile']);
  });

  it('navigates to the tasks page for task notifications', () => {
    navigateToNotification(router as unknown as Router, {
      ...base,
      type: NotificationType.Task,
      linkType: 'TASK',
      linkId: 'task-1',
    });

    expect(router.navigate).toHaveBeenCalledWith(['/tasks']);
  });

  it('navigates to a DM conversation when a conversationId is present', () => {
    navigateToNotification(router as unknown as Router, {
      ...base,
      type: NotificationType.Dm,
      linkType: 'MESSAGE',
      linkId: 'msg-1',
      conversationId: 'conv-1',
    });

    expect(router.navigate).toHaveBeenCalledWith(['/messages'], {
      queryParams: { conversationId: 'conv-1', messageId: 'msg-1' },
    });
  });

  it('navigates to a channel with a message anchor when linked to a message', () => {
    navigateToNotification(router as unknown as Router, {
      ...base,
      type: NotificationType.Reply,
      channel: 'chan-1',
      linkType: 'MESSAGE',
      linkId: 'msg-2',
    });

    expect(router.navigate).toHaveBeenCalledWith(['/messages'], {
      queryParams: { channelId: 'chan-1', messageId: 'msg-2' },
    });
  });

  it.each([NotificationType.Reply, NotificationType.Pinned])(
    'opens the workspace thread for %s',
    type => {
      navigateToNotification(router as unknown as Router, {
        ...base,
        type,
        workspaceId: 'workspace-2',
        conversationId: 'channel-2',
        threadId: 'root-2',
        replyId: 'reply-2',
      });

      expect(router.navigate).toHaveBeenCalledWith(['/messages'], {
        queryParams: {
          workspaceId: 'workspace-2',
          conversationId: 'channel-2',
          threadId: 'root-2',
          replyId: 'reply-2',
        },
      });
    }
  );

  it('uses channelId when reply context identifies a channel', () => {
    navigateToNotification(router as unknown as Router, {
      ...base,
      type: NotificationType.Reply,
      channel: 'channel-1',
      conversationId: 'channel-1',
      threadId: 'root-1',
    });

    expect(router.navigate).toHaveBeenCalledWith(['/messages'], {
      queryParams: { channelId: 'channel-1', threadId: 'root-1' },
    });
  });

  it('falls back to messages when no routing target can be derived', () => {
    navigateToNotification(router as unknown as Router, base);

    expect(router.navigate).toHaveBeenCalledWith(['/messages']);
  });

  it('does not navigate for account deleted notifications', () => {
    navigateToNotification(router as unknown as Router, {
      ...base,
      type: NotificationType.ChannelInvite,
      titleKey: 'notification.accountDeleted.title',
    });

    expect(router.navigate).not.toHaveBeenCalled();
  });

  it.each([
    ['notification.welcome.title'],
    ['notification.workspaceJoined.title'],
    ['notification.workspaceRemoved.title'],
    ['notification.calendarInvite.title'],
  ])('navigates to the workspace list page for %s', titleKey => {
    navigateToNotification(router as unknown as Router, {
      ...base,
      type: NotificationType.ChannelInvite,
      titleKey,
    });

    expect(router.navigate).toHaveBeenCalledWith(['/workspace/list']);
  });
});
