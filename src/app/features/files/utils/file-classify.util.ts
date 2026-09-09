import { FileEntry } from '../../../models';
import { FileCategory } from '../models/file-view.model';

const DESIGN_EXTENSIONS: readonly string[] = ['fig', 'sketch', 'xd', 'psd', 'ai'];
const CODE_EXTENSIONS: readonly string[] = [
  'ts',
  'js',
  'java',
  'py',
  'sql',
  'json',
  'html',
  'scss',
  'css',
  'md',
];

const extensionOf = (name: string): string => {
  const dot = name.lastIndexOf('.');
  return dot < 0 ? '' : name.slice(dot + 1).toLowerCase();
};

const categoryOf = (item: FileEntry): FileCategory | null => {
  const mime = (item.mimeType ?? '').toLowerCase();
  const extension = extensionOf(item.name);

  if (DESIGN_EXTENSIONS.includes(extension)) {
    return FileCategory.Design;
  }
  if (CODE_EXTENSIONS.includes(extension)) {
    return FileCategory.Code;
  }
  if (mime.startsWith('image/')) {
    return FileCategory.Images;
  }
  if (mime.startsWith('video/')) {
    return FileCategory.Videos;
  }
  if (mime) {
    return FileCategory.Documents;
  }
  return null;
};

export const matchesCategory = (item: FileEntry, category: FileCategory): boolean =>
  categoryOf(item) === category;

const BADGE_BY_EXTENSION: Readonly<Record<string, string>> = {
  pdf: 'pdf',
  fig: 'fig',
  sketch: 'skt',
  xd: 'skt',
  psd: 'skt',
  ai: 'skt',
  xls: 'xls',
  xlsx: 'xls',
  csv: 'xls',
  doc: 'doc',
  docx: 'doc',
  txt: 'doc',
  md: 'doc',
  png: 'img',
  jpg: 'img',
  jpeg: 'img',
  gif: 'img',
  webp: 'img',
  svg: 'img',
  mp4: 'vid',
  mov: 'vid',
  webm: 'vid',
  zip: 'zip',
  rar: 'zip',
  '7z': 'zip',
  tar: 'zip',
  gz: 'zip',
};

export const extensionBadgeOf = (fileName: string): string => {
  const extension = extensionOf(fileName);
  return BADGE_BY_EXTENSION[extension] ?? (extension.slice(0, 3) || 'file');
};
