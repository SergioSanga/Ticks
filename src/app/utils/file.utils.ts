const UNITS: readonly string[] = ['B', 'KB', 'MB', 'GB'];

export type FileTone = 'pdf' | 'image' | 'media' | 'sheet' | 'doc' | 'archive' | 'default';

export type MediaKind = 'image' | 'video' | 'audio' | 'file';

const SHEET_TYPES: readonly string[] = ['spreadsheet', 'excel', 'csv'];
const DOC_TYPES: readonly string[] = ['word', 'document', 'text/', 'presentation', 'powerpoint'];
const ARCHIVE_TYPES: readonly string[] = ['zip', 'rar', '7z', 'tar', 'gzip', 'compressed'];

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

  mediaKindFor(mimeType: string | null): MediaKind {
    const type = (mimeType ?? '').toLowerCase();
    if (type.startsWith('image/')) return 'image';
    if (type.startsWith('video/')) return 'video';
    if (type.startsWith('audio/')) return 'audio';
    return 'file';
  },

  isMedia(mimeType: string | null): boolean {
    return FileUtils.mediaKindFor(mimeType) !== 'file';
  },

  toneFor(mimeType: string | null): FileTone {
    const type = (mimeType ?? '').toLowerCase();
    if (type === 'application/pdf') return 'pdf';
    if (type.startsWith('image/')) return 'image';
    if (type.startsWith('video/') || type.startsWith('audio/')) return 'media';
    if (SHEET_TYPES.some(t => type.includes(t))) return 'sheet';
    if (DOC_TYPES.some(t => type.includes(t))) return 'doc';
    if (ARCHIVE_TYPES.some(t => type.includes(t))) return 'archive';
    return 'default';
  },

  extensionFor(fileName: string): string {
    const dot = fileName.lastIndexOf('.');
    if (dot < 0 || dot === fileName.length - 1) {
      return 'FILE';
    }
    return fileName
      .slice(dot + 1)
      .toUpperCase()
      .slice(0, 4);
  },

  iconFor(mimeType: string | null): string {
    const type = mimeType ?? '';
    if (type.startsWith('image/')) return 'syn-icon-file-preview';
    if (type.startsWith('video/')) return 'syn-icon-video';
    if (type.startsWith('audio/')) return 'syn-icon-mic';
    return 'syn-icon-files';
  },

  downloadBlob(blob: Blob, fileName: string): void {
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = fileName;
    anchor.style.display = 'none';
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    setTimeout(() => URL.revokeObjectURL(url), 0);
  },
};
