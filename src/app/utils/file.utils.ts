const UNITS: readonly string[] = ['B', 'KB', 'MB', 'GB'];

export const MAX_ATTACHMENTS_PER_MESSAGE = 10;
export const MAX_ATTACHMENT_BYTES = 100 * 1024 * 1024;

let localIdCounter = 0;

export const FileUtils = {
  localId(): string {
    const uuid = globalThis.crypto?.randomUUID;
    if (typeof uuid === 'function') {
      return uuid.call(globalThis.crypto);
    }
    localIdCounter += 1;
    return `attachment-${Date.now()}-${localIdCounter}`;
  },

  formatSize(bytes: number | null): string {
    if (bytes === null || bytes < 0) {
      return '';
    }
    let value = bytes;
    let unit = 0;
    while (value >= 1024 && unit < UNITS.length - 1) {
      value /= 1024;
      unit += 1;
    }
    const rounded = unit === 0 ? value : Math.round(value * 10) / 10;
    return `${rounded} ${UNITS[unit]}`;
  },

  isImage(mimeType: string | null): boolean {
    return (mimeType ?? '').startsWith('image/');
  },

  iconFor(mimeType: string | null): string {
    const type = mimeType ?? '';
    if (type.startsWith('image/')) return 'syn-icon-file-preview';
    if (type.startsWith('video/')) return 'syn-icon-video';
    if (type.startsWith('audio/')) return 'syn-icon-mic';
    return 'syn-icon-files';
  },
};
