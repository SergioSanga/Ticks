import { MessageSegment, MessageSegmentKind } from '../models/chat-view.model';

const SEGMENT_PATTERN = /(@\w+|\*\*[^*]+\*\*)/g;
const BOLD_DELIMITER = '**';
const MENTION_PREFIX = '@';

export function parseMessageBody(body: string): MessageSegment[] {
  if (typeof body !== 'string') {
    return [];
  }
  return body
    .split(SEGMENT_PATTERN)
    .filter(part => part.length > 0)
    .map(toSegment);
}

function toSegment(part: string): MessageSegment {
  if (part.startsWith(BOLD_DELIMITER) && part.endsWith(BOLD_DELIMITER)) {
    return { kind: MessageSegmentKind.Bold, value: part.slice(2, -2) };
  }

  if (part.startsWith(MENTION_PREFIX)) {
    return { kind: MessageSegmentKind.Mention, value: part };
  }

  return { kind: MessageSegmentKind.Text, value: part };
}
