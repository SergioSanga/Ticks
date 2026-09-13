import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { AuthStore } from '../../auth/store/auth.store';
import { WorkspaceStore } from '../../workspace/store/workspace.store';
import { ChannelsService } from '../../channels/services/channels.service';
import { Channel } from '../../channels/models/channel.model';
import { MessageService } from '../services/message.service';
import { MessageResponseDto, MessageType, WorkspaceMemberDto } from '../models/message-dto.model';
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
            getMessageById: jest.fn(),
            sendMessage: jest.fn(),
            getMessageReplies: jest.fn(),
            sendReply: jest.fn(),
            isFollowing: jest.fn().mockReturnValue(of({ following: false })),
            followThread: jest.fn().mockReturnValue(of(void 0)),
            unfollowThread: jest.fn().mockReturnValue(of(void 0)),
          },
        },
        {
          provide: WebSocketService,
          useValue: {
            connect: jest.fn(),
            disconnect: jest.fn(),
            isConnected: false,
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

  it('removes a message on delete', async () => {
    jest.spyOn(messageService, 'getWorkspaceMembers').mockReturnValue(of([memberA]));
    jest.spyOn(messageService, 'getMessages').mockReturnValue(of([dto({})]));

    await store.selectChannel(channel);

    simulateEvent('/topic/conversations/channel-1', {
      type: 'MESSAGE_DELETED',
      workspaceId: 'workspace-1',
      conversationId: 'channel-1',
      payload: dto({ id: 'msg-1', content: 'Hola', userId: 'user-1' }),
      occurredAt: '2024-06-01T11:00:00.000Z',
    });

    expect(store.messages()).toHaveLength(0);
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
});
