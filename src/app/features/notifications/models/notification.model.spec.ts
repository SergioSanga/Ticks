import {
  BackendNotificationDto,
  NotificationType,
  isSystemNotification,
  mapBackendNotification,
} from './notification.model';

describe('mapBackendNotification', () => {
  it.each([
    ['notification.reply.title', NotificationType.Reply],
    ['notification.messagePinned.title', NotificationType.Pinned],
  ])(
    'preserves message context and maps %s without deriving the actor from its title',
    (titleKey, type) => {
      const dto: BackendNotificationDto = {
        id: 'notification-1',
        userId: 'user-1',
        workspaceId: 'workspace-1',
        type: 'MESSAGE',
        titleKey,
        title: 'A reply arrived',
        message: 'Reply body',
        actorUserId: 'actor-1',
        linkType: 'MESSAGE',
        linkId: 'root-1',
        conversationId: 'channel-1',
        threadId: 'root-1',
        replyId: 'reply-1',
        threadPreview: 'Original body',
        replyPreview: 'Reply body',
        conversationName: 'general',
        read: false,
        createdAt: '2026-09-11T12:00:00Z',
        updatedAt: '2026-09-11T12:00:00Z',
      };

      expect(mapBackendNotification(dto)).toMatchObject({
        type,
        workspaceId: 'workspace-1',
        threadId: 'root-1',
        replyId: 'reply-1',
        threadPreview: 'Original body',
        replyPreview: 'Reply body',
        conversationName: 'general',
        user: { name: 'Usuario' },
      });
    }
  );
});

describe('isSystemNotification', () => {
  it.each([
    'notification.welcome.title',
    'notification.workspaceJoined.title',
    'notification.workspaceRemoved.title',
    'notification.profileUpdated.title',
    'notification.accountDeleted.title',
  ])('returns true for a system title key (%s)', titleKey => {
    expect(isSystemNotification({ titleKey })).toBe(true);
  });

  it('returns false for non-system notifications', () => {
    expect(isSystemNotification({ titleKey: 'notification.mention.title' })).toBe(false);
    expect(isSystemNotification({ titleKey: undefined })).toBe(false);
  });
});
