import { MessageSegment, MessageSegmentKind } from '../models/chat-view.model';

const UUID_PATTERN = '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}';
const SEGMENT_PATTERN = new RegExp(`(@${UUID_PATTERN}|@\\w+|\\*\\*[^*]+\\*\\*)`, 'g');
const BOLD_DELIMITER = '**';
const MENTION_PREFIX = '@';
const UUID_MENTION_PATTERN = new RegExp(`^@${UUID_PATTERN}$`);

export function parseMessageBody(
  body: string,
  mentionMap?: ReadonlyMap<string, string>
): MessageSegment[] {
  if (typeof body !== 'string') {
    return [];
  }
  return body
    .split(SEGMENT_PATTERN)
    .filter(part => part.length > 0)
    .map(part => toSegment(part, mentionMap));
}

function toSegment(part: string, mentionMap?: ReadonlyMap<string, string>): MessageSegment {
  if (part.startsWith(BOLD_DELIMITER) && part.endsWith(BOLD_DELIMITER)) {
    return { kind: MessageSegmentKind.Bold, value: part.slice(2, -2) };
  }

  if (part.startsWith(MENTION_PREFIX)) {
    if (UUID_MENTION_PATTERN.test(part) && mentionMap) {
      const uuid = part.slice(1);
      const display = mentionMap.get(uuid);
      if (display) {
        return { kind: MessageSegmentKind.Mention, value: `@${display}` };
      }
    }
    return { kind: MessageSegmentKind.Mention, value: part };
  }

  return { kind: MessageSegmentKind.Text, value: part };
}
