import { MessageSegmentKind } from '../models/chat-view.model';
import { parseMessageBody } from './message-body.util';

describe('message URL detection', () => {
  it('keeps query strings intact and excludes surrounding punctuation', () => {
    const body = 'See (https://example.com/a_(b)?q=@ada&x=2).';
    const segments = parseMessageBody(body);
    expect(segments.find(segment => segment.kind === MessageSegmentKind.Link)?.value).toBe(
      'https://example.com/a_(b)?q=@ada&x=2'
    );
    expect(segments.map(segment => segment.value).join('')).toBe(body);
  });

  it('preserves mentions and bold while detecting multiple links', () => {
    const segments = parseMessageBody('@ada **hello** HTTPS://example.com https://example.org');
    expect(segments.filter(segment => segment.kind === MessageSegmentKind.Link)).toHaveLength(2);
    expect(segments).toContainEqual({ kind: MessageSegmentKind.Mention, value: '@ada' });
    expect(segments).toContainEqual({ kind: MessageSegmentKind.Bold, value: 'hello' });
  });

  it('does not turn unsupported schemes or credential-bearing URLs into anchors', () => {
    expect(
      parseMessageBody('javascript:alert(1) https://user:password@example.com http://').some(
        segment => segment.kind === MessageSegmentKind.Link
      )
    ).toBe(false);
  });

  it('detects URLs inside bold formatting', () => {
    expect(parseMessageBody('**https://example.com**')).toEqual([
      { kind: MessageSegmentKind.Link, value: 'https://example.com' },
    ]);
  });
});
