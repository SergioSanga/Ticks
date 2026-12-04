import { TestBed } from '@angular/core/testing';
import { HttpErrorResponse } from '@angular/common/http';
import { of, Subject, throwError } from 'rxjs';
import { AuthStore } from '../../auth/store/auth.store';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { ChannelsService } from '../../channels/services/channels.service';
import { Channel } from '../../channels/models/channel.model';
import { MessageService } from '../services/message.service';
import {
  MessageResponseDto,
  MessageType,
  ReactionAggregateDto,
  WorkspaceMemberDto,
  PinnedMessagesResponseDto,
} from '../models/message-dto.model';
import { MessageStore } from './message.store';
import { WebSocketService } from '../../../core/services/websocket.service';
import { RealtimeMessageEvent } from '../utils/message.mapper';

type RealtimeHandler = (event: RealtimeMessageEvent) => void;

const realtimeHandlers = new Map<string, RealtimeHandler>();

function simulateEvent(topic: string, event: RealtimeMessageEvent): void {
  realtimeHandlers.get(topic)?.(event);
}

const memberA: WorkspaceMemberDto = {
  id: 'member-1',
  userId: 'user-1',
  username: 'ana',
  name: 'Ana',
  roleName: 'ADMIN',
  createdAt: '2024-01-01T00:00:00.000Z',
  isActive: true,
};

const memberB: WorkspaceMemberDto = {
  id: 'member-2',
  userId: 'user-2',
  username: 'bruno',
  name: 'Bruno',
  roleName: 'MEMBER',
  createdAt: '2024-01-01T00:00:00.000Z',
  isActive: true,
};

const memberC: WorkspaceMemberDto = {
  id: 'member-3',
  userId: 'user-3',
  username: 'carlos',
  name: 'Carlos',
  roleName: 'MEMBER',
  createdAt: '2024-01-01T00:00:00.000Z',
  isActive: true,
};

const channel: Channel = {
  id: 'channel-1',
  name: 'general',
  description: 'General channel',
  memberCount: 2,
  isPrivate: false,
  isFavorite: false,
  isJoined: true,
  createdAt: '2024-01-01T00:00:00.000Z',
  updatedAt: '2024-01-01T00:00:00.000Z',
};

const dto = (overrides: Partial<MessageResponseDto>): MessageResponseDto => ({
  id: 'msg-1',
  conversationId: 'channel-1',
  workspaceId: 'workspace-1',
  userId: 'user-1',
  parentId: null,
  content: 'Hola',
  messageType: MessageType.Text,
  edited: false,
  pinned: false,
  contentDeleted: false,
  createdAt: '2024-06-01T10:00:00.000Z',
  updatedAt: '2024-06-01T10:00:00.000Z',
  replyCount: 0,
  files: [],
  ...overrides,
});

describe('MessageStore', () => {
  let store: InstanceType<typeof MessageStore>;
  let messageService: MessageService;
  let channelsService: ChannelsService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AuthStore,
          useValue: { user: jest.fn(() => ({ id: 'user-1' })) },
        },
        {
          provide: WorkspaceStore,
          useValue: { selectedWorkspace: jest.fn(() => ({ id: 'workspace-1' })) },
        },
        {
          provide: ChannelsService,
          useValue: {
            loadWithMembership: jest.fn(),
            getChannelMembers: jest.fn().mockReturnValue(of([])),
          },
        },
        {
          provide: MessageService,
          useValue: {
            getWorkspaceMembers: jest.fn(),
            getMessages: jest.fn(),
            getPinnedMessages: jest
              .fn()
              .mockReturnValue(
                of({ messages: [], totalCount: 0, hasMore: false, canManage: true })
              ),
            setMessagePinned: jest.fn(),
            getMessageById: jest.fn(),
            sendMessage: jest.fn(),
            getMessageReplies: jest.fn(),
            sendReply: jest.fn(),
            isFollowing: jest.fn().mockReturnValue(of({ following: false })),
            followThread: jest.fn().mockReturnValue(of(void 0)),
            unfollowThread: jest.fn().mockReturnValue(of(void 0)),
            addReaction: jest.fn(),
            removeReaction: jest.fn(),
            deleteMessage: jest.fn(),
            getUnreadState: jest
              .fn()
              .mockReturnValue(
                of({ conversationId: 'channel-1', unreadCount: 0, firstUnreadMessageId: null })
              ),
            summarizeUnread: jest.fn(),
            markConversationRead: jest.fn().mockReturnValue(of(void 0)),
          },
        },
        {
          provide: WebSocketService,
          useValue: {
            connect: jest.fn(),
            disconnect: jest.fn(),
            isConnected: true,
            publish: jest.fn(),
            subscribe: jest.fn((topic: string, handler: RealtimeHandler) => {
              realtimeHandlers.set(topic, handler);
              return () => {
                realtimeHandlers.delete(topic);
              };
            }),
          },
        },
      ],
    });

    realtimeHandlers.clear();

    store = TestBed.inject(MessageStore);
    messageService = TestBed.inject(MessageService);
    channelsService = TestBed.inject(ChannelsService);
  });

  it('loads channels and resolves member identities', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest.spyOn(channelsService, 'loadWithMembership').mockReturnValue(of([channel]));

    await store.loadChannels();

    expect(channelsService.loadWithMembership).toHaveBeenCalledWith('workspace-1');
    expect(store.channels()).toEqual([channel]);
    expect(store.isLoading()).toBe(false);
    expect(store.error()).toBeNull();
  });

  describe('pinned messages', () => {
    beforeEach(() => {
      jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
      jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    });

    it('loads persisted pins and server count independently of visible messages', async () => {
      jest.spyOn(messageService, 'getPinnedMessages').mockReturnValue(
        of({
          messages: [dto({ id: 'old-message', pinned: true })],
          totalCount: 25,
          hasMore: true,
          canManage: false,
        })
      );
      await store.selectChannel(channel);
      expect(store.pinnedCount()).toBe(25);
      expect(store.pinnedMessages()[0].id).toBe('old-message');
      expect(store.canManagePins()).toBe(false);
      await store.selectChannel(channel);
      expect(store.pinnedCount()).toBe(25);
    });

    it('pins without opening a thread or losing reactions', async () => {
      jest.spyOn(messageService, 'getMessages').mockReturnValue(
        of([
          dto({
            reactions: [{ emoji: 'smile', count: 2, reacted: true }],
          }),
        ])
      );
      await store.selectChannel(channel);
      jest.spyOn(messageService, 'setMessagePinned').mockReturnValue(of(dto({ pinned: true })));
      jest.spyOn(messageService, 'getPinnedMessages').mockReturnValue(
        of({
          messages: [dto({ pinned: true })],
          totalCount: 1,
          hasMore: false,
          canManage: true,
        })
      );
      expect(await store.setMessagePinned('msg-1', true)).toBe(true);
      expect(store.messages()[0].pinned).toBe(true);
      expect(store.messages()[0].reactions).toEqual([{ emoji: 'smile', count: 2, reacted: true }]);
      expect(store.threadRoot()).toBeNull();
      expect(store.pinnedCount()).toBe(1);
    });

    it('does not optimistically change a pin when the server rejects permission', async () => {
      await store.selectChannel(channel);
      jest
        .spyOn(messageService, 'setMessagePinned')
        .mockReturnValue(throwError(() => new Error('Forbidden')));
      expect(await store.setMessagePinned('msg-1', true)).toBe(false);
      expect(store.messages()[0].pinned).toBe(false);
      expect(store.pinActionId()).toBeNull();
      expect(store.pinsError()).toBe('Forbidden');
    });

    it('ignores stale pin responses after changing channels', async () => {
      await store.selectChannel(channel);
      const pending = new Subject<PinnedMessagesResponseDto>();
      jest.spyOn(messageService, 'getPinnedMessages').mockReturnValueOnce(pending);
      const first = store.loadPinnedMessages();
      await store.selectChannel({ ...channel, id: 'channel-2' });
      pending.next({
        messages: [dto({ pinned: true })],
        totalCount: 99,
        hasMore: false,
        canManage: true,
      });
      pending.complete();
      await first;
      expect(store.activeChannelId()).toBe('channel-2');
      expect(store.pinnedCount()).toBe(0);
      expect(store.pinnedMessages()).toEqual([]);
    });

    it('refreshes pins on realtime events without inserting replies into the chat', async () => {
      await store.selectChannel(channel);
      const reply = dto({ id: 'pinned-reply', parentId: 'msg-1', pinned: true });
      jest.spyOn(messageService, 'getPinnedMessages').mockReturnValue(
        of({
          messages: [reply],
          totalCount: 1,
          hasMore: false,
          canManage: true,
        })
      );
      simulateEvent('/topic/conversations/channel-1', {
        type: 'MESSAGE_PINNED',
        workspaceId: 'workspace-1',
        conversationId: 'channel-1',
        payload: reply,
        occurredAt: dto({}).createdAt,
      });
      await Promise.resolve();
      expect(store.pinnedCount()).toBe(1);
      expect(store.messages().map(message => message.id)).toEqual(['msg-1']);
    });

    it('appends pages without duplicate messages', async () => {
      jest.spyOn(messageService, 'getPinnedMessages').mockReturnValueOnce(
        of({
          messages: [dto({ pinned: true })],
          totalCount: 2,
          hasMore: true,
          canManage: true,
        })
      );
      await store.selectChannel(channel);
      jest.spyOn(messageService, 'getPinnedMessages').mockReturnValueOnce(
        of({
          messages: [dto({ pinned: true }), dto({ id: 'msg-2', pinned: true })],
          totalCount: 2,
          hasMore: false,
          canManage: true,
        })
      );
      await store.loadPinnedMessages(true);
      expect(messageService.getPinnedMessages).toHaveBeenLastCalledWith(
        'workspace-1',
        'channel-1',
        1
      );
      expect(store.pinnedMessages()).toHaveLength(2);
      expect(store.pinnedCount()).toBe(2);
    });
  });

  describe('message history pagination', () => {
    const fullPage = Array.from({ length: 50 }, (_, index) =>
      dto({
        id: `page-${index}`,
        createdAt: `2024-06-01T10:00:${String(index).padStart(2, '0')}.000Z`,
      })
    );
    const olderPage = [dto({ id: 'older-0', createdAt: '2024-06-01T09:00:00.000Z' })];
    const futureCursor = '9999-12-31T23:59:59';
    const dayAfterJump = '2024-06-02T00:00:00';
    const prevDayMessage = dto({ id: 'prev-day', createdAt: '2024-05-31T23:59:00.000Z' });
    const boundaryPage = [prevDayMessage];
    const earlyDayPage = [
      prevDayMessage,
      ...Array.from({ length: 49 }, (_, index) =>
        dto({
          id: `early-${index}`,
          createdAt: `2024-06-01T08:00:${String(index).padStart(2, '0')}.000Z`,
        })
      ),
    ];

    const spyHistory = (
      handler: (options: { before?: string; limit?: number }) => MessageResponseDto[]
    ): void => {
      jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
      jest
        .spyOn(messageService, 'getMessages')
        .mockImplementation((_ws, _conv, options = {}) => of(handler(options)));
    };

    const windowPage = Array.from({ length: 5 }, (_, index) =>
      dto({
        id: `win-${index}`,
        createdAt: `2024-06-01T10:00:0${index}.000Z`,
      })
    );

    const setupJumpedWindow = async (): Promise<void> => {
      spyHistory(options => {
        if (options.before === dayAfterJump) return windowPage;
        if (options.before === futureCursor) {
          return [...windowPage, dto({ id: 'latest-root', createdAt: '2024-06-01T12:00:00.000Z' })];
        }
        return fullPage;
      });
      await store.selectChannel(channel);
      expect(await store.jumpToDate('2024-06-01')).toBe(true);
      expect(store.hasMoreNewer()).toBe(true);
    };

    it('requests older pages with the oldest cursor and preserves loaded messages', async () => {
      spyHistory(options => (options.before === fullPage[0].createdAt ? olderPage : fullPage));
      await store.selectChannel(channel);
      expect(store.hasMoreOlder()).toBe(true);

      expect(await store.loadOlderMessages()).toBe(true);

      expect(messageService.getMessages).toHaveBeenCalledWith('workspace-1', 'channel-1', {
        before: fullPage[0].createdAt,
        limit: 50,
      });
      const ids = store.messages().map(message => message.id);
      expect(ids[0]).toBe('older-0');
      expect(ids).toHaveLength(51);
      expect(ids.slice(1)).toEqual(fullPage.map(message => message.id));
      expect(store.hasMoreOlder()).toBe(false);
      expect(store.isLoadingOlder()).toBe(false);
    });

    it('marks a short initial page as fully loaded', async () => {
      spyHistory(() => fullPage.slice(0, 10));
      await store.selectChannel(channel);

      expect(store.hasMoreOlder()).toBe(false);
      expect(await store.loadOlderMessages()).toBe(false);
      expect(messageService.getMessages).toHaveBeenCalledTimes(1);
    });

    it('ignores repeated older requests while one is in flight', async () => {
      spyHistory(() => fullPage);
      await store.selectChannel(channel);
      const pending = new Subject<MessageResponseDto[]>();
      jest.spyOn(messageService, 'getMessages').mockReturnValueOnce(pending);

      const first = store.loadOlderMessages();
      const second = store.loadOlderMessages();

      expect(messageService.getMessages).toHaveBeenCalledTimes(2);
      pending.next(olderPage);
      pending.complete();
      expect(await first).toBe(true);
      expect(await second).toBe(false);
      expect(store.messages()[0].id).toBe('older-0');
      expect(store.isLoadingOlder()).toBe(false);
    });

    it('discards an older page that arrives after switching channels', async () => {
      spyHistory(() => fullPage);
      await store.selectChannel(channel);
      const pending = new Subject<MessageResponseDto[]>();
      jest.spyOn(messageService, 'getMessages').mockReturnValueOnce(pending);

      const load = store.loadOlderMessages();
      await store.selectChannel({ ...channel, id: 'channel-2' });
      pending.next(olderPage);
      pending.complete();

      expect(await load).toBe(false);
      expect(store.activeChannelId()).toBe('channel-2');
      expect(store.messages().map(message => message.id)).not.toContain('older-0');
      expect(store.isLoadingOlder()).toBe(false);
    });

    it('replaces the window on a date jump and flags newer messages', async () => {
      spyHistory(options => {
        if (options.before === dayAfterJump) return fullPage;
        if (options.before === fullPage[0].createdAt) return boundaryPage;
        if (options.before === futureCursor) {
          return [...fullPage, dto({ id: 'latest-root', createdAt: '2024-07-01T10:00:00.000Z' })];
        }
        return fullPage;
      });
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01')).toBe(true);

      expect(messageService.getMessages).toHaveBeenCalledWith('workspace-1', 'channel-1', {
        before: dayAfterJump,
        limit: 50,
      });
      expect(messageService.getMessages).toHaveBeenCalledWith('workspace-1', 'channel-1', {
        before: fullPage[0].createdAt,
        limit: 50,
      });
      expect(store.messages().map(message => message.id)).toEqual(
        fullPage.map(message => message.id)
      );
      expect(store.hasMoreOlder()).toBe(true);
      expect(store.hasMoreNewer()).toBe(true);
    });

    it('reports no newer messages when the window already holds the newest one', async () => {
      spyHistory(options => {
        if (options.before === dayAfterJump) return fullPage;
        if (options.before === fullPage[0].createdAt) return boundaryPage;
        if (options.before === futureCursor) return fullPage;
        return fullPage;
      });
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01')).toBe(true);
      expect(store.hasMoreNewer()).toBe(false);
      expect(store.hasMoreOlder()).toBe(true);
    });

    it('keeps the current window when nothing exists before the chosen date', async () => {
      spyHistory(options => {
        if (options.before === dayAfterJump) return [];
        if (options.before === futureCursor) return fullPage;
        return fullPage;
      });
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01')).toBe(false);
      expect(store.messages().map(message => message.id)).toEqual(
        fullPage.map(message => message.id)
      );
      expect(store.hasMoreNewer()).toBe(false);
    });

    it('trims the window to the first message of the chosen date', async () => {
      const mixedPage = [
        dto({ id: 'may-31', createdAt: '2024-05-31T22:00:00.000Z' }),
        ...Array.from({ length: 49 }, (_, index) =>
          dto({
            id: `day-${index}`,
            createdAt: `2024-06-01T08:00:${String(index).padStart(2, '0')}.000Z`,
          })
        ),
      ];
      spyHistory(() => mixedPage);
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01')).toBe(true);

      const ids = store.messages().map(message => message.id);
      expect(ids[0]).toBe('day-0');
      expect(ids).toHaveLength(49);
      expect(ids).not.toContain('may-31');
      expect(store.hasMoreOlder()).toBe(true);
    });

    it('walks back an extra page when the day exceeds the first page', async () => {
      spyHistory(options => {
        if (options.before === dayAfterJump) return fullPage;
        if (options.before === fullPage[0].createdAt) return earlyDayPage;
        if (options.before === futureCursor) return fullPage;
        return fullPage;
      });
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01')).toBe(true);

      expect(messageService.getMessages).toHaveBeenCalledWith('workspace-1', 'channel-1', {
        before: fullPage[0].createdAt,
        limit: 50,
      });
      const ids = store.messages().map(message => message.id);
      expect(ids).toHaveLength(99);
      expect(ids[0]).toBe('early-0');
      expect(ids[48]).toBe('early-48');
      expect(ids[49]).toBe(fullPage[0].id);
      expect(store.hasMoreOlder()).toBe(true);
      expect(store.isLoadingOlder()).toBe(false);
    });

    it('stops the history walk at the iteration cap', async () => {
      let walkFetches = 0;
      spyHistory(options => {
        if (options.before === dayAfterJump) return fullPage;
        if (options.before === futureCursor) return fullPage;
        if (options.before === fullPage[0].createdAt || walkFetches > 0) {
          const page = walkFetches;
          walkFetches += 1;
          const minute = 59 - page;
          return Array.from({ length: 50 }, (_, index) =>
            dto({
              id: `walk-${page}-${index}`,
              createdAt: `2024-06-01T09:${String(minute).padStart(2, '0')}:${String(index).padStart(
                2,
                '0'
              )}.000Z`,
            })
          );
        }
        return fullPage;
      });
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01')).toBe(true);

      expect(messageService.getMessages).toHaveBeenCalledTimes(13);
      expect(store.hasMoreOlder()).toBe(true);
      expect(store.messages()).toHaveLength(550);
      expect(store.isLoadingOlder()).toBe(false);
    });

    it('rejects malformed jump dates without calling the API', async () => {
      spyHistory(() => fullPage);
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01T00:00:00')).toBe(false);
      expect(await store.jumpToDate('not-a-date')).toBe(false);
      expect(messageService.getMessages).toHaveBeenCalledTimes(1);
    });

    it('connects to the window in a single newer request when pages overlap', async () => {
      await setupJumpedWindow();
      const newerPage = [
        ...windowPage,
        ...Array.from({ length: 45 }, (_, index) =>
          dto({
            id: `new-${index}`,
            createdAt: `2024-06-01T11:00:${String(index).padStart(2, '0')}.000Z`,
          })
        ),
      ];
      jest
        .spyOn(messageService, 'getMessages')
        .mockImplementation((_ws, _conv, options = {}) =>
          of(options.before === futureCursor ? newerPage : [])
        );

      expect(await store.loadNewerMessages()).toBe(true);

      expect(messageService.getMessages).toHaveBeenCalledWith('workspace-1', 'channel-1', {
        before: futureCursor,
        limit: 50,
      });
      const ids = store.messages().map(message => message.id);
      expect(ids).toHaveLength(50);
      expect(ids.slice(0, 5)).toEqual(windowPage.map(message => message.id));
      expect(store.hasMoreNewer()).toBe(false);
      expect(store.isLoadingNewer()).toBe(false);
    });

    it('marches down with a chained cursor until it overlaps the window', async () => {
      await setupJumpedWindow();
      const gapPage = Array.from({ length: 50 }, (_, index) =>
        dto({
          id: `gap-${index}`,
          createdAt: `2024-06-01T11:00:${String(index).padStart(2, '0')}.000Z`,
        })
      );
      jest.spyOn(messageService, 'getMessages').mockImplementation((_ws, _conv, options = {}) => {
        if (options.before === futureCursor) return of(gapPage);
        if (options.before === gapPage[0].createdAt) return of(windowPage.slice(2));
        return of([]);
      });

      expect(await store.loadNewerMessages()).toBe(true);

      expect(messageService.getMessages).toHaveBeenCalledWith('workspace-1', 'channel-1', {
        before: gapPage[0].createdAt,
        limit: 50,
      });
      const ids = store.messages().map(message => message.id);
      expect(ids).toHaveLength(55);
      expect(ids.slice(0, 5)).toEqual(windowPage.map(message => message.id));
      expect(ids.slice(5)).toEqual(gapPage.map(message => message.id));
      expect(store.hasMoreNewer()).toBe(false);
    });

    it('keeps the window when the gap exceeds the iteration cap', async () => {
      await setupJumpedWindow();
      const endlessPage = Array.from({ length: 50 }, (_, index) =>
        dto({
          id: `far-${index}`,
          createdAt: `2024-07-01T11:00:${String(index).padStart(2, '0')}.000Z`,
        })
      );
      jest.spyOn(messageService, 'getMessages').mockImplementation(() => of(endlessPage));

      expect(await store.loadNewerMessages()).toBe(false);

      expect(store.messages().map(message => message.id)).toEqual(
        windowPage.map(message => message.id)
      );
      expect(store.hasMoreNewer()).toBe(true);
      expect(store.isLoadingNewer()).toBe(false);
    });

    it('drops messages older than the window when the newest page spans the whole history', async () => {
      const olderDay = dto({ id: 'older-day', createdAt: '2024-05-31T22:00:00.000Z' });
      const loneDayMessage = dto({ id: 'lone-day', createdAt: '2024-06-01T10:00:00.000Z' });
      const nextDayMessage = dto({ id: 'next-day', createdAt: '2024-06-02T09:00:00.000Z' });
      const wholeHistory = [olderDay, loneDayMessage, nextDayMessage];
      spyHistory(options => {
        if (options.before === dayAfterJump) return [olderDay, loneDayMessage];
        return wholeHistory;
      });
      await store.selectChannel(channel);

      expect(await store.jumpToDate('2024-06-01')).toBe(true);
      expect(store.messages().map(message => message.id)).toEqual(['lone-day']);
      expect(store.hasMoreNewer()).toBe(true);

      expect(await store.loadNewerMessages()).toBe(true);

      const ids = store.messages().map(message => message.id);
      expect(ids).toEqual(['lone-day', 'next-day']);
      expect(ids).not.toContain('older-day');
      expect(store.hasMoreNewer()).toBe(false);
      expect(store.isLoadingNewer()).toBe(false);
    });

    it('discards the part of the overlapping page older than the window', async () => {
      await setupJumpedWindow();
      const tailOlder = dto({ id: 'tail-old', createdAt: '2024-06-01T09:59:00.000Z' });
      const leadingNewer = dto({ id: 'newer-0', createdAt: '2024-06-01T10:30:00.000Z' });
      jest
        .spyOn(messageService, 'getMessages')
        .mockImplementation((_ws, _conv, options = {}) =>
          of(options.before === futureCursor ? [tailOlder, ...windowPage, leadingNewer] : [])
        );

      expect(await store.loadNewerMessages()).toBe(true);

      const ids = store.messages().map(message => message.id);
      expect(ids).toEqual([...windowPage.map(message => message.id), 'newer-0']);
      expect(ids).not.toContain('tail-old');
      expect(store.hasMoreNewer()).toBe(false);
      expect(store.isLoadingNewer()).toBe(false);
    });

    it('ignores realtime messages while the window is not at the newest', async () => {
      await setupJumpedWindow();

      simulateEvent('/topic/conversations/channel-1', {
        type: 'MESSAGE_CREATED',
        workspaceId: 'workspace-1',
        conversationId: 'channel-1',
        payload: dto({ id: 'rt-new', content: 'En vivo', userId: 'user-2' }),
        occurredAt: '2024-06-01T13:00:00.000Z',
      });

      expect(store.messages().map(message => message.id)).toEqual(
        windowPage.map(message => message.id)
      );
    });

    it('blocks sending from a jumped window until the latest page is restored', async () => {
      await setupJumpedWindow();

      expect(await store.sendMessage('Hola')).toBe(false);
      expect(messageService.sendMessage).not.toHaveBeenCalled();

      jest
        .spyOn(messageService, 'getMessages')
        .mockImplementation((_ws, _conv, options = {}) => of(options.before ? [] : fullPage));
      expect(await store.returnToLatest()).toBe(true);
      expect(store.hasMoreNewer()).toBe(false);
      expect(store.messages().map(message => message.id)).toEqual(
        fullPage.map(message => message.id)
      );
    });
  });

  it('does nothing when no workspace is selected', async () => {
    (TestBed.inject(WorkspaceStore).selectedWorkspace as jest.Mock).mockReturnValue(null);

    await store.loadChannels();

    expect(channelsService.loadWithMembership).not.toHaveBeenCalled();
    expect(store.channels()).toEqual([]);
  });

  it('maps messages for the selected channel', async () => {
    (TestBed.inject(WorkspaceStore).selectedWorkspace as jest.Mock).mockReturnValue({
      id: 'workspace-1',
    });
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(channelsService, 'loadWithMembership').mockReturnValue(of([channel]));
    await store.loadChannels();

    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));

    await store.selectChannel(channel);

    expect(store.activeChannel()).toBe(channel);
    expect(store.messages()).toHaveLength(1);
    expect(store.messages()[0].author.name).toBe('Ana');
    expect(store.messageGroups()).toHaveLength(1);
  });

  it('navigates to empty state when no workspace is selected on channel select', async () => {
    (TestBed.inject(WorkspaceStore).selectedWorkspace as jest.Mock).mockReturnValue(null);

    await store.selectChannel(channel);

    expect(store.activeChannel()).toBe(channel);
    expect(store.messages()).toEqual([]);
    expect(store.isLoading()).toBe(false);
  });

  it('sends a message and appends it to the thread', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([]));
    jest
      .spyOn(messageService, 'sendMessage')
      .mockReturnValue(of(dto({ id: 'msg-2', content: 'Mundo' })));

    await store.selectChannel(channel);
    const sent = await store.sendMessage('Mundo');

    expect(sent).toBe(true);
    expect(store.messages()).toHaveLength(1);
    expect(store.messages()[0].body).toBe('Mundo');
  });

  it('rejects blank messages', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([]));
    await store.selectChannel(channel);

    const sent = await store.sendMessage('   ');
    expect(sent).toBe(false);
    expect(messageService.sendMessage).not.toHaveBeenCalled();
  });

  it('opens a thread and loads its replies', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest
      .spyOn(messageService, 'getMessageReplies')
      .mockReturnValue(of([dto({ id: 'reply-1', parentId: 'msg-1' })]));

    await store.selectChannel(channel);
    const root = store.messages()[0];
    await store.openThread(root);

    expect(store.threadRoot()?.id).toBe(root.id);
    expect(store.threadReplies()).toHaveLength(1);
  });

  it('fetches an old root and highlights its target reply', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([]));
    jest
      .spyOn(messageService, 'getMessageById')
      .mockReturnValue(of(dto({ id: 'old-root', content: 'Mensaje anterior' })));
    jest
      .spyOn(messageService, 'getMessageReplies')
      .mockReturnValue(of([dto({ id: 'target-reply', parentId: 'old-root' })]));

    await store.selectChannel(channel);
    await store.openThreadById('old-root', 'target-reply');

    expect(messageService.getMessageById).toHaveBeenCalledWith(
      'workspace-1',
      'channel-1',
      'old-root'
    );
    expect(store.threadRoot()?.id).toBe('old-root');
    expect(store.highlightedReplyId()).toBe('target-reply');
  });

  it('closes the thread', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);
    store.closeThread();

    expect(store.threadRoot()).toBeNull();
    expect(store.threadReplies()).toEqual([]);
  });

  it('sends a reply and increments the thread count', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));
    jest
      .spyOn(messageService, 'sendReply')
      .mockReturnValue(of(dto({ id: 'reply-1', parentId: 'msg-1', replyCount: 1 })));

    await store.selectChannel(channel);
    const root = store.messages()[0];
    await store.openThread(root);

    const sent = await store.sendReply('Respuesta');

    expect(sent).toBe(true);
    expect(store.threadReplies()).toHaveLength(1);
    expect(store.messages()[0].threadCount).toBe(1);
  });

  it('does not increment the thread count for the realtime echo of a local reply', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));
    jest
      .spyOn(messageService, 'sendReply')
      .mockReturnValue(of(dto({ id: 'reply-echo', parentId: 'msg-1' })));

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);
    await store.sendReply('Respuesta');
    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_CREATED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'reply-echo', parentId: 'msg-1' }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.threadReplies()).toHaveLength(1);
    expect(store.messages()[0].threadCount).toBe(1);
  });

  it('keeps an explicitly unfollowed thread unfollowed after replying', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({ following: false })]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));
    jest
      .spyOn(messageService, 'sendReply')
      .mockReturnValue(of(dto({ id: 'reply-1', parentId: 'msg-1', following: true })));

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);
    await store.sendReply('Respuesta');

    expect(store.threadIsFollowing()).toBe(false);
    expect(store.threadRoot()?.isFollowing).toBe(false);
    expect(store.messages()[0].isFollowing).toBe(false);
  });

  it('propagates follow changes to the thread root and message list', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({ following: true })]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));
    jest.spyOn(messageService, 'isFollowing').mockReturnValue(of({ following: true }));

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);
    await store.unfollowThread();

    expect(store.threadIsFollowing()).toBe(false);
    expect(store.threadRoot()?.isFollowing).toBe(false);
    expect(store.messages()[0].isFollowing).toBe(false);
  });

  it('subscribes to the active channel topic and appends created messages', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([]));

    await store.selectChannel(channel);

    expect(realtimeHandlers.has('/topic/conversations/channel-1')).toBe(true);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_CREATED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'rt-1', content: 'En vivo', userId: 'user-2' }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()).toHaveLength(1);
    expect(store.messages()[0].id).toBe('rt-1');
    expect(store.messages()[0].body).toBe('En vivo');
  });

  it('deduplicates a created message that is echoed back for the sender', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ id: 'echo-1', content: 'Mio', userId: 'user-1' })]));

    await store.selectChannel(channel);
    expect(store.messages()).toHaveLength(1);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_CREATED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'echo-1', content: 'Mio', userId: 'user-1' }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()).toHaveLength(1);
  });

  it('ignores realtime events for a different conversation', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_CREATED',
      workspaceId: 'workspace-1',
      conversationId: 'other-channel',
      payload: dto({ id: 'stale-1', content: 'Otro canal', userId: 'user-2' }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()).toHaveLength(0);
  });

  it('routes a created reply into the open thread only', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));

    await store.selectChannel(channel);
    const root = store.messages()[0];
    await store.openThread(root);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_CREATED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({
        id: 'reply-rt',
        parentId: 'msg-1',
        content: 'Respuesta en vivo',
        userId: 'user-2',
      }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.threadReplies()).toHaveLength(1);
    expect(store.threadReplies()[0].id).toBe('reply-rt');
    expect(store.messages()).toHaveLength(1);
  });

  it('replaces a message on update', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_UPDATED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'msg-1', content: 'Editado en vivo', userId: 'user-1' }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()).toHaveLength(1);
    expect(store.messages()[0].body).toBe('Editado en vivo');
  });

  it('applies a realtime reaction without opening a thread', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));

    await store.selectChannel(channel);
    expect(store.threadRoot()).toBeNull();

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_ADDED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'msg-1', emoji: '👍', userId: 'user-2', count: 1 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.threadRoot()).toBeNull();
    expect(store.threadReplies()).toEqual([]);
    expect(store.messages()).toHaveLength(1);
    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 1, reacted: false }]);
  });

  it('keeps the sender reaction visible when the add event echoes back', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 1, reacted: true }] })]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_ADDED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'msg-1', emoji: '👍', userId: 'user-1', count: 1 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 1, reacted: true }]);
  });

  it('keeps the removed reaction hidden when the remove event echoes back', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 1, reacted: true }] })]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_REMOVED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'msg-1', emoji: '👍', userId: 'user-1', count: 0 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()[0].reactions).toEqual([]);
  });

  it('updates the open thread root reaction by id and keeps the thread open', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 1, reacted: true }] })]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);
    expect(store.threadRoot()?.id).toBe('msg-1');

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_REMOVED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'msg-1', emoji: '👍', userId: 'user-1', count: 0 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.threadRoot()?.id).toBe('msg-1');
    expect(store.threadRoot()?.reactions).toEqual([]);
  });

  it('updates a thread reply reaction by id without touching the root', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(
      of([
        dto({
          id: 'reply-1',
          parentId: 'msg-1',
          content: 'Respuesta',
          reactions: [{ emoji: '👍', count: 1, reacted: true }],
        }),
      ])
    );

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_REMOVED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'reply-1', emoji: '👍', userId: 'user-1', count: 0 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.threadReplies()).toHaveLength(1);
    expect(store.threadReplies()[0].id).toBe('reply-1');
    expect(store.threadReplies()[0].reactions).toEqual([]);
    expect(store.threadRoot()?.id).toBe('msg-1');
  });

  it('unhighlights the remaining reaction when my remove echo leaves other reactors', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 2, reacted: true }] })]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_REMOVED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'msg-1', emoji: '👍', userId: 'user-1', count: 1 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 1, reacted: false }]);
  });

  it('keeps my reaction highlighted when another user reacts with the same emoji', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 1, reacted: true }] })]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_ADDED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'msg-1', emoji: '👍', userId: 'user-2', count: 2 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 2, reacted: true }]);
  });

  it('keeps my reaction highlighted when another user removes theirs', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 2, reacted: true }] })]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'REACTION_REMOVED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { messageId: 'msg-1', emoji: '👍', userId: 'user-2', count: 1 },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 1, reacted: true }]);
  });

  it('reconciles the optimistic reaction with the addReaction response', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 1, reacted: false }] })]));
    jest
      .spyOn(messageService, 'addReaction')
      .mockReturnValue(of<ReactionAggregateDto>({ emoji: '👍', count: 3, reacted: true }));

    await store.selectChannel(channel);
    const result = await store.toggleReaction('msg-1', '👍');

    expect(result).toBe(true);
    expect(messageService.addReaction).toHaveBeenCalledTimes(1);
    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 3, reacted: true }]);
    expect(store.isReactionLoading()).toBe(false);
    expect(store.error()).toBeNull();
  });

  it('ignores a second toggle for the same emoji while one is in flight', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 1, reacted: false }] })]));
    const pending = new Subject<ReactionAggregateDto>();
    jest.spyOn(messageService, 'addReaction').mockReturnValue(pending);

    await store.selectChannel(channel);
    const first = store.toggleReaction('msg-1', '👍');
    const second = await store.toggleReaction('msg-1', '👍');

    expect(second).toBe(false);
    expect(messageService.addReaction).toHaveBeenCalledTimes(1);

    pending.next({ emoji: '👍', count: 2, reacted: true });
    pending.complete();
    await first;

    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 2, reacted: true }]);
    expect(store.isReactionLoading()).toBe(false);
  });

  it('rolls back the reaction when the request fails', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
    jest
      .spyOn(messageService, 'getMessages')
      .mockReturnValue(of([dto({ reactions: [{ emoji: '👍', count: 1, reacted: false }] })]));
    jest.spyOn(messageService, 'addReaction').mockReturnValue(throwError(() => new Error('boom')));

    await store.selectChannel(channel);
    const result = await store.toggleReaction('msg-1', '👍');

    expect(result).toBe(false);
    expect(store.messages()[0].reactions).toEqual([{ emoji: '👍', count: 1, reacted: false }]);
    expect(store.isReactionLoading()).toBe(false);
    expect(store.error()).toBe('boom');
  });

  it('removes a message on delete', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_DELETED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'msg-1', content: 'Hola', userId: 'user-1', contentDeleted: true }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()).toHaveLength(0);
  });

  it('deletes a message through the service and removes it from state', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'deleteMessage').mockReturnValue(of(dto({ contentDeleted: true })));

    await store.selectChannel(channel);
    const result = await store.deleteMessage('msg-1');

    expect(messageService.deleteMessage).toHaveBeenCalledWith('workspace-1', 'channel-1', 'msg-1');
    expect(result).toBe(true);
    expect(store.messages()).toHaveLength(0);
    expect(store.error()).toBeNull();
  });

  it('keeps the message when the delete request fails', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest
      .spyOn(messageService, 'deleteMessage')
      .mockReturnValue(throwError(() => new Error('boom')));

    await store.selectChannel(channel);
    const result = await store.deleteMessage('msg-1');

    expect(result).toBe(false);
    expect(store.messages()).toHaveLength(1);
    expect(store.error()).toBe('boom');
  });

  it('decrements the thread reply badge when a reply is deleted', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));
    jest
      .spyOn(messageService, 'sendReply')
      .mockReturnValue(of(dto({ id: 'reply-1', parentId: 'msg-1' })));
    jest.spyOn(messageService, 'deleteMessage').mockReturnValue(of(dto({ contentDeleted: true })));

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);
    await store.sendReply('Respuesta');
    expect(store.messages()[0].threadCount).toBe(1);

    const result = await store.deleteMessage('reply-1', 'msg-1');

    expect(result).toBe(true);
    expect(store.threadReplies()).toHaveLength(0);
    expect(store.messages()[0].threadCount).toBeUndefined();
  });

  it('decrements the reply badge once when the realtime echo follows a local delete', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    jest.spyOn(messageService, 'getMessageReplies').mockReturnValue(of([]));
    const sendReply = jest.spyOn(messageService, 'sendReply');
    sendReply.mockReturnValueOnce(of(dto({ id: 'reply-1', parentId: 'msg-1' })));
    sendReply.mockReturnValueOnce(of(dto({ id: 'reply-2', parentId: 'msg-1' })));
    jest.spyOn(messageService, 'deleteMessage').mockReturnValue(of(dto({ contentDeleted: true })));

    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);
    await store.sendReply('Una');
    await store.sendReply('Dos');
    expect(store.messages()[0].threadCount).toBe(2);

    await store.deleteMessage('reply-1', 'msg-1');
    expect(store.messages()[0].threadCount).toBe(1);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_DELETED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'reply-1', parentId: 'msg-1', userId: 'user-1', contentDeleted: true }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()[0].threadCount).toBe(1);
    expect(store.threadReplies()).toHaveLength(1);
  });

  it('updates the reply badge when another user deletes a reply', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({ replyCount: 2 })]));

    await store.selectChannel(channel);
    expect(store.messages()[0].threadCount).toBe(2);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_DELETED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'reply-9', parentId: 'msg-1', userId: 'user-2', contentDeleted: true }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()).toHaveLength(1);
    expect(store.messages()[0].threadCount).toBe(1);
  });

  it('disconnects realtime and stops subscriptions', () => {
    const realtime = TestBed.inject(WebSocketService);

    store.disconnectRealtime();

    expect(realtime.disconnect).toHaveBeenCalled();
  });

  it('clears all chat state on resetChat', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(channelsService, 'loadWithMembership').mockReturnValue(of([channel]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
    await store.loadChannels();
    await store.selectChannel(channel);
    await store.openThread(store.messages()[0]);

    expect(store.channels()).toHaveLength(1);
    expect(store.activeChannel()).not.toBeNull();
    expect(store.messages()).toHaveLength(1);
    expect(store.threadRoot()).not.toBeNull();

    store.resetChat();

    expect(store.channels()).toEqual([]);
    expect(store.activeChannel()).toBeNull();
    expect(store.messages()).toEqual([]);
    expect(store.channelMembers()).toEqual([]);
    expect(store.threadRoot()).toBeNull();
    expect(store.threadReplies()).toEqual([]);
    expect(store.directMessages()).toEqual([]);
    expect(store.directChannels()).toEqual([]);
  });

  it('unsubscribes realtime on resetChat', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([]));
    await store.selectChannel(channel);

    expect(realtimeHandlers.has('/topic/conversations/channel-1')).toBe(true);

    store.resetChat();

    expect(realtimeHandlers.has('/topic/conversations/channel-1')).toBe(false);
  });

  it('clears existing channels before loading channels for a workspace', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(channelsService, 'loadWithMembership').mockReturnValue(of([channel]));
    await store.loadChannels();
    expect(store.channels()).toHaveLength(1);

    (TestBed.inject(WorkspaceStore).selectedWorkspace as jest.Mock).mockReturnValue({
      id: 'workspace-2',
    });
    jest.spyOn(channelsService, 'loadWithMembership').mockReturnValue(of([]));
    await store.loadChannels();

    expect(store.channels()).toEqual([]);
  });

  describe('typing indicator', () => {
    const typingTopic = '/topic/conversations/channel-1';

    beforeEach(() => {
      jest.useFakeTimers();
      jest
        .spyOn(messageService, 'getWorkspaceMembers')
        .mockReturnValue(of([memberA, memberB, memberC]));
      jest.spyOn(messageService, 'getMessages').mockReturnValue(of([]));
    });

    afterEach(() => {
      jest.useRealTimers();
    });

    const typingEvent = (
      type: 'USER_TYPING' | 'USER_STOPPED_TYPING',
      userId: string
    ): RealtimeMessageEvent => ({
      type,
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: { userId },
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    it('publishes typing:start once per channel and typing:stop after 3s of inactivity', async () => {
      const realtime = TestBed.inject(WebSocketService);
      await store.selectChannel(channel);

      store.typingActivity();
      store.typingActivity();

      expect(realtime.publish).toHaveBeenCalledTimes(1);
      expect(realtime.publish).toHaveBeenCalledWith('/app/channels/channel-1/typing/start');

      jest.advanceTimersByTime(3000);

      expect(realtime.publish).toHaveBeenCalledTimes(2);
      expect(realtime.publish).toHaveBeenLastCalledWith('/app/channels/channel-1/typing/stop');
    });

    it('does not publish when no channel is active', () => {
      const realtime = TestBed.inject(WebSocketService);

      store.typingActivity();

      expect(realtime.publish).not.toHaveBeenCalled();
    });

    it('restarts the inactivity window on further typing', async () => {
      const realtime = TestBed.inject(WebSocketService);
      await store.selectChannel(channel);

      store.typingActivity();
      jest.advanceTimersByTime(2000);
      store.typingActivity();
      jest.advanceTimersByTime(2000);

      expect(realtime.publish).toHaveBeenCalledTimes(1);

      jest.advanceTimersByTime(1000);

      expect(realtime.publish).toHaveBeenCalledTimes(2);
      expect(realtime.publish).toHaveBeenLastCalledWith('/app/channels/channel-1/typing/stop');
    });

    it('stops typing when a message is sent', async () => {
      const realtime = TestBed.inject(WebSocketService);
      jest
        .spyOn(messageService, 'sendMessage')
        .mockReturnValue(of(dto({ id: 'msg-2', content: 'Mundo' })));
      await store.selectChannel(channel);

      store.typingActivity();
      jest.advanceTimersByTime(1000);
      await store.sendMessage('Mundo');

      expect(realtime.publish).toHaveBeenCalledWith('/app/channels/channel-1/typing/stop');
    });

    it('lists typing users by name and skips the current user', async () => {
      await store.selectChannel(channel);

      simulateEvent(typingTopic, typingEvent('USER_TYPING', 'user-2'));
      simulateEvent(typingTopic, typingEvent('USER_TYPING', 'user-1'));

      expect(store.typingNames()).toEqual(['Bruno']);
    });

    it('shows multiple typing users in arrival order', async () => {
      await store.selectChannel(channel);

      simulateEvent(typingTopic, typingEvent('USER_TYPING', 'user-3'));
      simulateEvent(typingTopic, typingEvent('USER_TYPING', 'user-2'));

      expect(store.typingNames()).toEqual(['Carlos', 'Bruno']);
    });

    it('clears a user on typing:stop', async () => {
      await store.selectChannel(channel);

      simulateEvent(typingTopic, typingEvent('USER_TYPING', 'user-2'));
      expect(store.typingNames()).toEqual(['Bruno']);

      simulateEvent(typingTopic, typingEvent('USER_STOPPED_TYPING', 'user-2'));
      expect(store.typingNames()).toEqual([]);
    });

    it('auto-removes a user after 3s without a stop event', async () => {
      await store.selectChannel(channel);

      simulateEvent(typingTopic, typingEvent('USER_TYPING', 'user-2'));
      expect(store.typingNames()).toEqual(['Bruno']);

      jest.advanceTimersByTime(3000);

      expect(store.typingNames()).toEqual([]);
    });

    it('clears typing state when switching channels', async () => {
      await store.selectChannel(channel);
      simulateEvent(typingTopic, typingEvent('USER_TYPING', 'user-2'));
      expect(store.typingNames()).toEqual(['Bruno']);

      await store.selectChannel({ ...channel, id: 'channel-2' });

      expect(store.typingNames()).toEqual([]);
    });
  });
  describe('unread state', () => {
    const unreadTopic = '/topic/conversations/channel-1';
    const unreadDto = (unreadCount: number) => ({
      conversationId: 'channel-1',
      unreadCount,
      firstUnreadMessageId: unreadCount > 0 ? 'msg-9' : null,
    });
    const summaryDto = {
      conversationId: 'channel-1',
      unreadCount: 12,
      summarizedCount: 12,
      firstUnreadMessageId: 'msg-9',
      summary: 'El equipo revisó Docker',
    };

    beforeEach(() => {
      jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA, memberB]));
      jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));
      jest.spyOn(messageService, 'getUnreadState').mockReturnValue(of(unreadDto(12)));
    });

    it('loads the unread state when a channel is selected', async () => {
      await store.selectChannel(channel);

      expect(messageService.getUnreadState).toHaveBeenCalledWith('workspace-1', 'channel-1');
      expect(store.unreadState()?.unreadCount).toBe(12);
      expect(store.unreadState()?.firstUnreadMessageId).toBe('msg-9');
    });

    it('hides the banner when there is nothing unread', async () => {
      jest.spyOn(messageService, 'getUnreadState').mockReturnValue(of(unreadDto(0)));

      await store.selectChannel(channel);

      expect(store.unreadState()).toBeNull();
    });

    it('keeps the chat working when the unread request fails', async () => {
      jest
        .spyOn(messageService, 'getUnreadState')
        .mockReturnValue(throwError(() => new HttpErrorResponse({ status: 403 })));

      await store.selectChannel(channel);

      expect(store.unreadState()).toBeNull();
      expect(store.error()).toBeNull();
    });

    it('does not summarize with fewer than two unread messages', async () => {
      jest.spyOn(messageService, 'getUnreadState').mockReturnValue(of(unreadDto(1)));
      await store.selectChannel(channel);

      await store.summarizeUnread();

      expect(messageService.summarizeUnread).not.toHaveBeenCalled();
      expect(store.unreadSummary()).toBeNull();
    });

    it('stores the summary and never marks the conversation as read', async () => {
      jest.spyOn(messageService, 'summarizeUnread').mockReturnValue(of(summaryDto));
      await store.selectChannel(channel);

      await store.summarizeUnread();

      expect(messageService.summarizeUnread).toHaveBeenCalledWith('workspace-1', 'channel-1');
      expect(store.unreadSummary()?.summary).toBe('El equipo revisó Docker');
      expect(store.unreadSummaryLoading()).toBe(false);
      expect(store.unreadState()?.unreadCount).toBe(12);
      expect(messageService.markConversationRead).not.toHaveBeenCalled();
    });

    it('does not send a second summarize request while one is in flight', async () => {
      const pending = new Subject<typeof summaryDto>();
      jest.spyOn(messageService, 'summarizeUnread').mockReturnValue(pending);
      await store.selectChannel(channel);

      const first = store.summarizeUnread();
      await store.summarizeUnread();

      expect(messageService.summarizeUnread).toHaveBeenCalledTimes(1);
      expect(store.unreadSummaryLoading()).toBe(true);

      pending.next(summaryDto);
      pending.complete();
      await first;

      expect(store.unreadSummary()?.summary).toBe('El equipo revisó Docker');
      expect(store.unreadSummaryLoading()).toBe(false);
    });

    it('shows the backend message when the summary fails', async () => {
      jest.spyOn(messageService, 'summarizeUnread').mockReturnValue(
        throwError(
          () =>
            new HttpErrorResponse({
              status: 502,
              error: { message: 'No se pudo generar el resumen en este momento' },
            })
        )
      );
      await store.selectChannel(channel);

      await store.summarizeUnread();

      expect(store.unreadSummaryError()).toBe('No se pudo generar el resumen en este momento');
      expect(store.unreadSummary()).toBeNull();
      expect(store.unreadSummaryLoading()).toBe(false);
    });

    it('falls back to the default summary error when the backend sends no message', async () => {
      jest
        .spyOn(messageService, 'summarizeUnread')
        .mockReturnValue(throwError(() => new HttpErrorResponse({ status: 504 })));
      await store.selectChannel(channel);

      await store.summarizeUnread();

      expect(store.unreadSummaryError()).toBe('No se pudo generar el resumen en este momento.');
    });

    it('clears the summary panel without touching the unread count', async () => {
      jest.spyOn(messageService, 'summarizeUnread').mockReturnValue(of(summaryDto));
      await store.selectChannel(channel);
      await store.summarizeUnread();

      store.closeUnreadSummary();

      expect(store.unreadSummary()).toBeNull();
      expect(store.unreadSummaryError()).toBeNull();
      expect(store.unreadState()?.unreadCount).toBe(12);
    });

    it('clears the unread count only after a successful read POST', async () => {
      await store.selectChannel(channel);

      await store.markConversationRead();

      expect(messageService.markConversationRead).toHaveBeenCalledWith('workspace-1', 'channel-1');
      expect(store.unreadState()).toBeNull();
    });

    it('keeps the unread count when the read POST fails', async () => {
      jest
        .spyOn(messageService, 'markConversationRead')
        .mockReturnValue(throwError(() => new Error('network down')));
      await store.selectChannel(channel);

      await store.markConversationRead();

      expect(store.unreadState()?.unreadCount).toBe(12);
    });

    it('refreshes the unread count on a realtime message from another author', async () => {
      const getUnreadState = jest
        .spyOn(messageService, 'getUnreadState')
        .mockReturnValueOnce(of(unreadDto(12)))
        .mockReturnValue(of(unreadDto(13)));
      await store.selectChannel(channel);

      simulateEvent(unreadTopic, {
        type: 'MESSAGE_CREATED',
        conversationId: 'channel-1',
        payload: dto({ id: 'msg-2', userId: 'user-2', content: 'nuevo' }),
      } as RealtimeMessageEvent);
      await Promise.resolve();
      await Promise.resolve();

      expect(getUnreadState).toHaveBeenCalledTimes(2);
      expect(store.unreadState()?.unreadCount).toBe(13);
    });

    it('does not refresh the unread count for own messages', async () => {
      const getUnreadState = jest
        .spyOn(messageService, 'getUnreadState')
        .mockReturnValue(of(unreadDto(12)));
      await store.selectChannel(channel);

      simulateEvent(unreadTopic, {
        type: 'MESSAGE_CREATED',
        conversationId: 'channel-1',
        payload: dto({ id: 'msg-3', userId: 'user-1', content: 'mio' }),
      } as RealtimeMessageEvent);
      await Promise.resolve();

      expect(getUnreadState).toHaveBeenCalledTimes(1);
    });

    it('resets unread state when switching channels', async () => {
      await store.selectChannel(channel);
      expect(store.unreadState()?.unreadCount).toBe(12);

      jest.spyOn(messageService, 'getUnreadState').mockReturnValue(of(unreadDto(0)));
      await store.selectChannel({ ...channel, id: 'channel-2' });

      expect(store.unreadState()).toBeNull();
      expect(store.unreadSummary()).toBeNull();
    });
  });
});
