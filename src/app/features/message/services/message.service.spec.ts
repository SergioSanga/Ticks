import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { MessageService } from './message.service';
import { MessageResponseDto, MessageType, WorkspaceMemberDto } from '../models/message-dto.model';

const dto: MessageResponseDto = {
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
};

const member: WorkspaceMemberDto = {
  id: 'member-1',
  userId: 'user-1',
  username: 'ana',
  name: 'Ana',
  roleName: 'ADMIN',
  createdAt: '2024-01-01T00:00:00.000Z',
  isActive: true,
};

describe('MessageService', () => {
  let service: MessageService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(MessageService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('gets messages with the workspace header', () => {
    service.getMessages('workspace-1', 'channel-1').subscribe(messages => {
      expect(messages).toEqual([dto]);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/messages');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush([dto]);
  });

  it('sends cursor pagination params when provided', () => {
    service
      .getMessages('workspace-1', 'channel-1', { before: '2024-06-01T10:00:00', limit: 50 })
      .subscribe();

    const req = httpMock.expectOne(
      request =>
        request.url === '/api/v1/conversations/channel-1/messages' &&
        request.params.has('before') &&
        request.params.has('limit')
    );
    expect(req.request.params.get('before')).toBe('2024-06-01T10:00:00');
    expect(req.request.params.get('limit')).toBe('50');
    req.flush([dto]);
  });

  it('loads a page of channel pins with workspace context', () => {
    service.getPinnedMessages('workspace-1', 'channel-1', 2).subscribe();
    const req = httpMock.expectOne('/api/v1/channels/channel-1/pins?page=2&size=20');
    expect(req.request.method).toBe('GET');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush({ messages: [], totalCount: 0, hasMore: false, canManage: false });
  });

  it.each([
    [true, 'POST'],
    [false, 'DELETE'],
  ] as const)('sets pin=%s using %s', (pinned, method) => {
    service.setMessagePinned('workspace-1', 'msg-1', pinned).subscribe();
    const req = httpMock.expectOne('/api/v1/messages/msg-1/pin');
    expect(req.request.method).toBe(method);
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush({ ...dto, pinned });
  });

  it('sends a text message', () => {
    service.sendMessage('workspace-1', 'channel-1', 'Hola mundo').subscribe(result => {
      expect(result).toEqual(dto);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/messages');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ content: 'Hola mundo', messageType: MessageType.Text });
    req.flush(dto);
  });

  it('updates a message', () => {
    service.updateMessage('workspace-1', 'channel-1', 'msg-1', 'Editado').subscribe(result => {
      expect(result).toEqual(dto);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/messages/msg-1');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ content: 'Editado' });
    req.flush(dto);
  });

  it('deletes a message', () => {
    service.deleteMessage('workspace-1', 'channel-1', 'msg-1').subscribe(result => {
      expect(result).toEqual(dto);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/messages/msg-1');
    expect(req.request.method).toBe('DELETE');
    req.flush(dto);
  });

  it('gets message replies', () => {
    service.getMessageReplies('workspace-1', 'channel-1', 'msg-1').subscribe(replies => {
      expect(replies).toEqual([dto]);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/messages/msg-1/replies');
    expect(req.request.method).toBe('GET');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush([dto]);
  });

  it('gets one message for an old thread deep link', () => {
    service.getMessageById('workspace-1', 'channel-1', 'msg-1').subscribe(result => {
      expect(result).toEqual(dto);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/messages/msg-1');
    expect(req.request.method).toBe('GET');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush(dto);
  });

  it('sends a reply', () => {
    service.sendReply('workspace-1', 'channel-1', 'msg-1', 'Respuesta').subscribe(result => {
      expect(result).toEqual(dto);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/messages/msg-1/replies');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ content: 'Respuesta', messageType: MessageType.Text });
    req.flush(dto);
  });

  it('gets workspace members', () => {
    service.getWorkspaceMembers('workspace-1').subscribe(members => {
      expect(members).toEqual([member]);
    });

    const req = httpMock.expectOne('/api/v1/workspaces/workspace-1/members');
    expect(req.request.method).toBe('GET');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush([member]);
  });

  it('gets the unread state of a conversation with the workspace header', () => {
    const state = { conversationId: 'channel-1', unreadCount: 12, firstUnreadMessageId: 'msg-9' };
    service.getUnreadState('workspace-1', 'channel-1').subscribe(result => {
      expect(result).toEqual(state);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/unread');
    expect(req.request.method).toBe('GET');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush(state);
  });

  it('requests the unread summary with a POST and workspace header', () => {
    const summary = {
      conversationId: 'channel-1',
      unreadCount: 12,
      summarizedCount: 12,
      firstUnreadMessageId: 'msg-9',
      summary: 'El equipo revisó Docker',
    };
    service.summarizeUnread('workspace-1', 'channel-1').subscribe(result => {
      expect(result).toEqual(summary);
    });

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/unread-summary');
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush(summary);
  });

  it('marks a conversation as read with a POST', () => {
    service.markConversationRead('workspace-1', 'channel-1').subscribe();

    const req = httpMock.expectOne('/api/v1/conversations/channel-1/read');
    expect(req.request.method).toBe('POST');
    expect(req.request.headers.get('X-Workspace-Id')).toBe('workspace-1');
    req.flush(null, { status: 204, statusText: 'No Content' });
  });
});
