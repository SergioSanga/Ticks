import { Notification, NotificationType } from '../models/notification.model';
import { AvatarColor } from '../../workspace/models/chat-view.model';
import { clusterNotifications, getClusterKey } from './notification-grouping';

const notification = (overrides: Partial<Notification> = {}): Notification => ({
  id: 'n1',
  type: NotificationType.Mention,
  user: { name: 'Alice', initials: 'A', color: AvatarColor.Blurple },
  title: 'Title',
  createdAt: '2026-09-11T12:00:00Z',
  read: false,
  ...overrides,
});

describe('getClusterKey', () => {
  it('keys direct messages by conversation', () => {
    expect(getClusterKey(notification({ type: NotificationType.Dm, conversationId: 'c1' }))).toBe(
      'dm:c1'
    );
  });

  it('keys thread replies by thread, falling back to conversation then id', () => {
    expect(
      getClusterKey(
        notification({ type: NotificationType.Reply, conversationId: 'c1', threadId: 't1' })
      )
    ).toBe('thread:t1');
    expect(
      getClusterKey(notification({ type: NotificationType.Reply, conversationId: 'c1' }))
    ).toBe('conv:c1');
    expect(getClusterKey(notification({ type: NotificationType.Reply }))).toBe('id:n1');
  });

  it('keys mentions by conversation with an id fallback', () => {
    expect(
      getClusterKey(notification({ type: NotificationType.Mention, conversationId: 'c1' }))
    ).toBe('mention:c1');
    expect(getClusterKey(notification({ type: NotificationType.Mention }))).toBe('id:n1');
  });

  it('never groups other types', () => {
    expect(getClusterKey(notification({ type: NotificationType.Task, linkId: 'x' }))).toBe('id:n1');
    expect(
      getClusterKey(
        notification({ type: NotificationType.Pinned, conversationId: 'c1', threadId: 't1' })
      )
    ).toBe('id:n1');
  });

  it('keeps dm and mention keys distinct for the same conversation', () => {
    const dm = getClusterKey(notification({ type: NotificationType.Dm, conversationId: 'c1' }));
    const mention = getClusterKey(
      notification({ type: NotificationType.Mention, conversationId: 'c1' })
    );
    expect(dm).not.toBe(mention);
  });
});

describe('clusterNotifications', () => {
  it('collapses notifications sharing a key, preserving newest-first member order', () => {
    const items = [
      notification({ id: 'dm2', type: NotificationType.Dm, conversationId: 'c1' }),
      notification({ id: 'task', type: NotificationType.Task }),
      notification({ id: 'dm1', type: NotificationType.Dm, conversationId: 'c1' }),
    ];

    const clusters = clusterNotifications(items);

    expect(clusters).toHaveLength(2);
    expect(clusters[0].key).toBe('dm:c1');
    expect(clusters[0].items.map(item => item.id)).toEqual(['dm2', 'dm1']);
    expect(clusters[1].key).toBe('id:task');
  });

  it('orders clusters by the position of their newest member', () => {
    const items = [
      notification({ id: 'a', type: NotificationType.Mention, conversationId: 'c1' }),
      notification({ id: 'b', type: NotificationType.Dm, conversationId: 'c1' }),
      notification({ id: 'c', type: NotificationType.Mention, conversationId: 'c1' }),
    ];

    const clusters = clusterNotifications(items);

    expect(clusters.map(cluster => cluster.key)).toEqual(['mention:c1', 'dm:c1']);
    expect(clusters[0].items.map(item => item.id)).toEqual(['a', 'c']);
  });

  it('counts unread members per cluster', () => {
    const items = [
      notification({ id: 'a', type: NotificationType.Dm, conversationId: 'c1' }),
      notification({ id: 'b', type: NotificationType.Dm, conversationId: 'c1', read: true }),
      notification({ id: 'c', type: NotificationType.Dm, conversationId: 'c1' }),
    ];

    const [cluster] = clusterNotifications(items);

    expect(cluster.unreadCount).toBe(2);
  });

  it('returns singletons for items without a shared key', () => {
    const items = [
      notification({ id: 'a', type: NotificationType.Task }),
      notification({ id: 'b', type: NotificationType.Profile }),
    ];

    const clusters = clusterNotifications(items);

    expect(clusters.map(cluster => cluster.items.length)).toEqual([1, 1]);
  });
});
