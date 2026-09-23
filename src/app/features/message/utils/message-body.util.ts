import { MessageSegment, MessageSegmentKind } from '../models/chat-view.model';

const SEGMENT_PATTERN =
  /(https?:\/\/[^\s<>"'`]+|@\w+|\*\*[^*]+\*\*|~~[^~]+~~|`[^`]+`|(?<![\w*])_[^_\n]+_(?![\w*]))/gi;
const CODE_DELIMITER = '`';
const MENTION_PREFIX = '@';

const WRAPPERS: readonly { readonly delimiter: string; readonly kind: MessageSegmentKind }[] = [
  { delimiter: '**', kind: MessageSegmentKind.Bold },
  { delimiter: '~~', kind: MessageSegmentKind.Strike },
  { delimiter: '_', kind: MessageSegmentKind.Italic },
];

export function parseMessageBody(body: string): MessageSegment[] {
  if (typeof body !== 'string') {
    return [];
  }
  return body
    .split(SEGMENT_PATTERN)
    .filter(part => part.length > 0)
    .flatMap(part => {
      if (/^https?:\/\//i.test(part)) return linkSegments(part);
      if (isWrapped(part, CODE_DELIMITER)) {
        return [{ kind: MessageSegmentKind.Code, value: part.slice(1, -1) }];
      }
      const wrapper = WRAPPERS.find(candidate => isWrapped(part, candidate.delimiter));
      if (wrapper) {
        const inner = part.slice(wrapper.delimiter.length, -wrapper.delimiter.length);
        return parseMessageBody(inner).map(segment => ({
          ...segment,
          kind: segment.kind === MessageSegmentKind.Text ? wrapper.kind : segment.kind,
        }));
      }
      return [toSegment(part)];
    });
}

function isWrapped(part: string, delimiter: string): boolean {
  return (
    part.length > delimiter.length * 2 &&
    part.startsWith(delimiter) &&
    part.endsWith(delimiter)
  );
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
