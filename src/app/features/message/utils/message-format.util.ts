import { Marked } from 'marked';
import { TextUtils } from '../../../utils';

const markdown = new Marked({
  breaks: true,
  gfm: true,
  renderer: {
    html: ({ text }) => TextUtils.escapeHtml(text),
    image: ({ text }) => TextUtils.escapeHtml(text),
    link({ href, tokens }) {
      const label = this.parser.parseInline(tokens);
      try {
        const url = new URL(href);
        if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password)
          return label;
        return `<a class="syn-link message__link" href="${TextUtils.escapeHtml(href)}" target="_blank" rel="noopener noreferrer">${label}</a>`;
      } catch {
        return label;
      }
    },
  },
  extensions: [
    {
      name: 'mention',
      level: 'inline',
      start: source => source.indexOf('@'),
      tokenizer(source) {
        const match = /^@[\w.-]+/.exec(source);
        return match ? { type: 'mention', raw: match[0], text: match[0] } : undefined;
      },
      renderer: token =>
        `<span class="syn-link syn-link--mention message__mention">${TextUtils.escapeHtml(token['text'] as string)}</span>`,
    },
  ],
});

/** HTML is always escaped; Angular also sanitizes the rendered result. */
export function renderMessageBody(content: string | null | undefined): string {
  return markdown.parse(content ?? '', { async: false });
}

function escapeMarkdown(text: string): string {
  return text
    .replace(/\u200B/g, '')
    .replace(/\u00a0/g, ' ')
    .split(/(https?:\/\/[^\s<>]+)/gi)
    .map(part =>
      /^https?:\/\//i.test(part) ? `<${part}>` : part.replace(/([\\`*_{}[\]<>~#|.+-])/g, '\\$1')
    )
    .join('');
}

function wrapInline(content: string, delimiter: string): string {
  const trimmed = content.trim();
  if (!trimmed) return content;
  const start = content.indexOf(trimmed);
  return (
    content.slice(0, start) +
    delimiter +
    trimmed +
    delimiter +
    content.slice(start + trimmed.length)
  );
}

function serializeNode(node: Node): string {
  if (node.nodeType === Node.TEXT_NODE) return escapeMarkdown(node.textContent ?? '');
  if (!(node instanceof HTMLElement)) return '';
  if (node.classList.contains('syn-link--mention')) return node.textContent ?? '';
  if (node.tagName === 'CODE') {
    const text = (node.textContent ?? '').replace(/\u200B/g, '');
    const longest = Math.max(0, ...(text.match(/`+/g) ?? []).map(run => run.length));
    const delimiter = '`'.repeat(longest + 1);
    return `${delimiter} ${text} ${delimiter}`;
  }
  const content = serializeChildren(node);
  switch (node.tagName) {
    case 'BR':
      return '\n';
    case 'B':
    case 'STRONG':
      return wrapInline(content, '**');
    case 'I':
    case 'EM':
      return wrapInline(content, '*');
    case 'S':
    case 'STRIKE':
    case 'DEL':
      return wrapInline(content, '~~');
    case 'BLOCKQUOTE':
      return (
        '\n' +
        content
          .trim()
          .split('\n')
          .map(line => `> ${line}`)
          .join('\n') +
        '\n'
      );
    case 'UL':
    case 'OL':
      return (
        '\n' +
        Array.from(node.children)
          .map((item, index) => {
            const marker = node.tagName === 'OL' ? `${index + 1}. ` : '- ';
            const lines = Array.from(item.childNodes)
              .map(serializeNode)
              .join('')
              .trim()
              .split('\n');
            return marker + lines.join('\n' + ' '.repeat(marker.length));
          })
          .join('\n') +
        '\n'
      );
    case 'DIV':
    case 'P':
      return content + (content.endsWith('\n') ? '' : '\n');
    default:
      return content;
  }
}

function serializeChildren(node: Node): string {
  return Array.from(node.childNodes).reduce((text, child) => {
    const block = child instanceof HTMLElement && ['DIV', 'P'].includes(child.tagName);
    const separator = block && text && !text.endsWith('\n') ? '\n' : '';
    return text + separator + serializeNode(child);
  }, '');
}

/** Keep the existing text content API, persisting formatting as Markdown. */
export function serializeMessageEditor(editor: HTMLElement): string {
  return serializeChildren(editor).trim();
}
