import { MessageResponseDto, MessageType } from '../models/message-dto.model';
import { MemberIdentity, toFlatMessage, toFlatMessages } from './message.mapper';

const dto = (overrides: Partial<MessageResponseDto>): MessageResponseDto => ({
  id: 'msg-1',
  conversationId: 'channel-1',
  workspaceId: 'workspace-1',
  userId: 'user-2',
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

const members = new Map<string, MemberIdentity>([['user-2', { name: 'Bruno', initials: 'BR' }]]);

describe('message mapper realtime helpers', () => {
  it('maps a single dto to a flat message with author identity', () => {
    const message = toFlatMessage(dto({}), 'user-1', members);

    expect(message.id).toBe('msg-1');
    expect(message.body).toBe('Hola');
    expect(message.author.name).toBe('Bruno');
    expect(message.author.initials).toBe('BR');
    expect(message.createdAt).toBe('2024-06-01T10:00:00.000Z');
  });

  it('falls back to the current user label for the sender', () => {
    const message = toFlatMessage(dto({ userId: 'user-1' }), 'user-1', new Map());

    expect(message.author.name).toBe('Tú');
    expect(message.author.initials).toBe('TU');
  });

  it('drops deleted messages', () => {
    const result = toFlatMessages([dto({ contentDeleted: true })], 'user-1', members, new Map());

    expect(result).toEqual([]);
  });
});
