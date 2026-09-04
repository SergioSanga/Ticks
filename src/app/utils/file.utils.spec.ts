import { FileUtils } from './file.utils';

describe('FileUtils.formatSize', () => {
  it.each([
    [0, '0 B'],
    [512, '512 B'],
    [1024, '1 KB'],
    [2048, '2 KB'],
    [1536, '1.5 KB'],
    [1024 * 1024, '1 MB'],
    [1024 * 1024 * 1024, '1 GB'],
  ])('formats %i bytes as %s', (bytes, expected) => {
    expect(FileUtils.formatSize(bytes)).toBe(expected);
  });

  it('returns an empty string for unknown sizes', () => {
    expect(FileUtils.formatSize(null)).toBe('');
    expect(FileUtils.formatSize(-1)).toBe('');
  });
});

describe('FileUtils.isImage', () => {
  it('detects image mime types', () => {
    expect(FileUtils.isImage('image/png')).toBe(true);
    expect(FileUtils.isImage('application/pdf')).toBe(false);
    expect(FileUtils.isImage(null)).toBe(false);
  });
});

describe('FileUtils.iconFor', () => {
  it.each([
    ['image/png', 'syn-icon-file-preview'],
    ['video/mp4', 'syn-icon-video'],
    ['audio/mpeg', 'syn-icon-mic'],
    ['application/pdf', 'syn-icon-files'],
    [null, 'syn-icon-files'],
  ])('maps %s to %s', (mime, expected) => {
    expect(FileUtils.iconFor(mime)).toBe(expected);
  });
});

describe('FileUtils.localId', () => {
  it('uses crypto.randomUUID when available', () => {
    const randomUUID = jest.fn(() => 'uuid-1');
    Object.defineProperty(globalThis, 'crypto', {
      value: { randomUUID },
      configurable: true,
    });

    expect(FileUtils.localId()).toBe('uuid-1');
  });

  it('falls back to a unique id outside a secure context', () => {
    Object.defineProperty(globalThis, 'crypto', { value: {}, configurable: true });

    const first = FileUtils.localId();
    const second = FileUtils.localId();

    expect(first).not.toBe(second);
    expect(first).toMatch(/^attachment-/);
  });
});
