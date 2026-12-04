import { renderMessageBody, serializeMessageEditor } from './message-format.util';

function roundTrip(html: string): HTMLElement {
  const editor = document.createElement('div');
  editor.innerHTML = html;
  const result = document.createElement('div');
  result.innerHTML = renderMessageBody(serializeMessageEditor(editor));
  return result;
}

describe('message formatting persistence', () => {
  it('round trips combined inline formats, mentions and links', () => {
    const body = roundTrip(
      '<b>Hello <i>Ada</i></b> <s>old</s> <code>a * b ` c</code> @ada https://example.com/a_b?q=1'
    );
    expect(body.querySelector('strong em')?.textContent).toBe('Ada');
    expect(body.querySelector('del')?.textContent).toBe('old');
    expect(body.querySelector('code')?.textContent).toBe('a * b ` c');
    expect(body.querySelector('.message__mention')?.textContent).toBe('@ada');
    expect(body.querySelector('a')?.getAttribute('href')).toBe('https://example.com/a_b?q=1');
  });

  it('round trips quotes and both kinds of lists', () => {
    const body = roundTrip(
      '<blockquote>quoted <b>words</b></blockquote><ul><li>one</li><li>two</li></ul><ol><li>first</li><li>second</li></ol>'
    );
    expect(body.querySelector('blockquote strong')?.textContent).toBe('words');
    expect([...body.querySelectorAll('ul li')].map(li => li.textContent)).toEqual(['one', 'two']);
    expect([...body.querySelectorAll('ol li')].map(li => li.textContent)).toEqual([
      'first',
      'second',
    ]);
  });

  it('preserves literal markup, multiline text and whitespace around formats', () => {
    const body = roundTrip('literal *stars* &lt;script&gt;<br><b> bold </b>end');
    expect(body.textContent).toContain('literal *stars* <script>');
    expect(body.querySelector('script')).toBeNull();
    expect(body.querySelector('br')).not.toBeNull();
    expect(body.querySelector('strong')?.textContent).toBe('bold');
    expect(body.textContent).toContain(' bold end');
  });

  it('escapes stored HTML and refuses unsafe links and remote images', () => {
    const el = document.createElement('div');
    el.innerHTML = renderMessageBody(
      '<img src=x onerror=alert(1)> [x](javascript:alert) ![image](https://example.com/tracking.png) https://user:pass@example.com'
    );
    expect(el.querySelector('img, script, a')).toBeNull();
    expect(el.textContent).toContain('<img src=x onerror=alert(1)>');
  });

  it('keeps legacy bold, mentions and shared URLs readable', () => {
    const el = document.createElement('div');
    el.innerHTML = renderMessageBody('@ada **hello** https://example.com');
    expect(el.querySelector('strong')?.textContent).toBe('hello');
    expect(el.querySelector('.message__mention')?.textContent).toBe('@ada');
    expect(el.querySelector('a')?.getAttribute('href')).toBe('https://example.com');
  });

  it('renders missing content as an empty body instead of throwing', () => {
    expect(renderMessageBody(null)).toBe('');
    expect(renderMessageBody(undefined)).toBe('');
  });
  it('preserves formatting inside a word and literal list markers', () => {
    const body = roundTrip('pre<i>middle</i>post<br>1. plain<br>- text');
    expect(body.querySelector('em')?.textContent).toBe('middle');
    expect(body.querySelector('ol, ul')).toBeNull();
    expect(body.textContent).toContain('1. plain');
  });

  it('preserves browser block line breaks without adding blank lines', () => {
    const editor = document.createElement('div');
    editor.innerHTML = 'one<div>two</div><div>three</div>';
    expect(serializeMessageEditor(editor)).toBe('one\ntwo\nthree');
  });
});
