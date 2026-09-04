import { MessageResponseDto, MessageType } from '../models/message-dto.model';
import {
  formatFullTimestamp,
  MemberIdentity,
  toFlatMessage,
  toFlatMessages,
} from './message.mapper';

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

  it('carries author identity metadata for the profile panel', () => {
    const withUsername = new Map<string, MemberIdentity>([
      ['user-2', { name: 'Bruno', initials: 'BR', username: 'bruno', roleName: 'MEMBER' }],
    ]);
    const message = toFlatMessage(dto({}), 'user-1', withUsername);

    expect(message.author.userId).toBe('user-2');
    expect(message.author.username).toBe('bruno');
    expect(message.author.roleName).toBe('MEMBER');
  });

  it('formats a full localized timestamp for hover metadata', () => {
    const timestamp = formatFullTimestamp('2024-06-01T10:00:00.000Z');

    expect(typeof timestamp).toBe('string');
    expect(timestamp.length).toBeGreaterThan(0);
  });

  it('returns the raw value when the timestamp cannot be parsed', () => {
    expect(formatFullTimestamp('not-a-date')).toBe('not-a-date');
  });
});

describe('message mapper attachments', () => {
  it('leaves attachments undefined when the message carries no files', () => {
    const message = toFlatMessage(dto({}), 'user-1', members);

    expect(message.attachments).toBeUndefined();
  });

  it('maps files preserving order and flagging images', () => {
    const message = toFlatMessage(
      dto({
        files: [
          {
            fileItemId: 'file-1',
            fileName: 'photo.png',
            mimeType: 'image/png',
            fileSize: 2048,
            orderIndex: 0,
          },
          {
            fileItemId: 'file-2',
            fileName: 'report.pdf',
            mimeType: 'application/pdf',
            fileSize: 4096,
            orderIndex: 1,
          },
        ],
      }),
      'user-1',
      members
    );

    expect(message.attachments?.map(a => a.fileItemId)).toEqual(['file-1', 'file-2']);
    expect(message.attachments?.[0].isImage).toBe(true);
    expect(message.attachments?.[1].isImage).toBe(false);
    expect(message.attachments?.[1].fileSize).toBe(4096);
  });

  it('treats a missing mime type as a non-image attachment', () => {
    const message = toFlatMessage(
      dto({
        files: [
          {
            fileItemId: 'file-3',
            fileName: 'unknown.bin',
            mimeType: null as unknown as string,
            fileSize: null as unknown as number,
            orderIndex: 0,
          },
        ],
      }),
      'user-1',
      members
    );

    expect(message.attachments?.[0].isImage).toBe(false);
    expect(message.attachments?.[0].mimeType).toBeNull();
    expect(message.attachments?.[0].fileSize).toBeNull();
  });
});
