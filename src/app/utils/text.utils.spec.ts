import { TextUtils } from './text.utils';

describe('mention query offsets', () => {
  it.each(['@ad', 'hola @ad', 'hola  @ad', 'hola\t@ad', 'hola\n@ad'])(
    'starts at the at sign in %s',
    text => {
      const result = TextUtils.getMentionQueryAtCaret(text, text.length)!;
      expect(result).toEqual({ query: 'ad', start: text.indexOf('@') });
      expect(TextUtils.replaceMention(text, result.start, text.length, '@ada').text).toBe(
        text.slice(0, text.indexOf('@')) + '@ada '
      );
    }
  );

  it('does not treat email addresses as mentions', () => {
    expect(TextUtils.getMentionQueryAtCaret('ada@example', 11)).toBeNull();
  });
});
