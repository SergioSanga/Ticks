import { MessageSegment, MessageSegmentKind } from '../models/chat-view.model';

const SEGMENT_PATTERN = /(https?:\/\/[^\s<>"'`]+|@\w+|\*\*[^*]+\*\*)/gi;
const BOLD_DELIMITER = '**';
const MENTION_PREFIX = '@';

export function parseMessageBody(body: string): MessageSegment[] {
  if (typeof body !== 'string') {
    return [];
  }
  return body
    .split(SEGMENT_PATTERN)
    .filter(part => part.length > 0)
    .flatMap(part => {
      if (/^https?:\/\//i.test(part)) return linkSegments(part);
      if (part.startsWith(BOLD_DELIMITER) && part.endsWith(BOLD_DELIMITER)) {
        return parseMessageBody(part.slice(2, -2)).map(segment => ({
          ...segment,
          kind: segment.kind === MessageSegmentKind.Text ? MessageSegmentKind.Bold : segment.kind,
        }));
      }
      return [toSegment(part)];
    });
}

function linkSegments(part: string): MessageSegment[] {
  let url = part.replace(/[.,!?:;*]+$/, '');
  while (url.endsWith(')') && url.split(')').length > url.split('(').length) url = url.slice(0, -1);
  try {
    const parsed = new URL(url);
    if (parsed.username || parsed.password) throw new Error('URL contains credentials');
    return [
      { kind: MessageSegmentKind.Link, value: url },
      ...(part.length > url.length
        ? [{ kind: MessageSegmentKind.Text, value: part.slice(url.length) }]
        : []),
    ];
  } catch {
    return [{ kind: MessageSegmentKind.Text, value: part }];
  }
}

function toSegment(part: string): MessageSegment {
  if (part.startsWith(MENTION_PREFIX)) {
    return { kind: MessageSegmentKind.Mention, value: part };
  }

  return { kind: MessageSegmentKind.Text, value: part };
}
