export class TextUtils {
  static initialsOf(name: string): string {
    if (typeof name !== 'string' || name.trim().length === 0) {
      return 'U';
    }
    const initials = name
      .split(' ')
      .filter(Boolean)
      .map(part => part.charAt(0).toUpperCase())
      .slice(0, 2)
      .join('');
    return initials || 'U';
  }

  static truncate(text: string, maxLength: number): string {
    if (typeof text !== 'string') {
      return '';
    }
    if (text.length <= maxLength) {
      return text;
    }
    return text.slice(0, Math.max(0, maxLength - 1)).trimEnd() + '…';
  }

  static escapeHtml(text: string): string {
    if (typeof text !== 'string') {
      return '';
    }
    return text
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  static getMentionQueryAtCaret(
    text: string,
    caret: number
  ): { query: string; start: number } | null {
    if (typeof text !== 'string' || typeof caret !== 'number') {
      return null;
    }
    const slice = text.slice(0, caret);
    const match = slice.match(/(^|\s)@([A-Za-z0-9._-]*)$/);
    if (!match) {
      return null;
    }
    const fullMatch = match[0];
    const query = match[2] ?? '';
    const start = caret - query.length - 1;
    if (fullMatch.startsWith(' ')) {
      return { query, start: start + 1 };
    }
    return { query, start };
  }

  static replaceMention(
    text: string,
    start: number,
    end: number,
    mention: string
  ): { text: string; caret: number } {
    if (typeof text !== 'string' || typeof mention !== 'string') {
      return { text: '', caret: 0 };
    }
    const before = text.slice(0, start);
    const after = text.slice(end);
    const inserted = mention.endsWith(' ') ? mention : mention + ' ';
    const nextText = before + inserted + after;
    return { text: nextText, caret: before.length + inserted.length };
  }
}
