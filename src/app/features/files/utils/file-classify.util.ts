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

export const categoryOf = (item: FileEntry): FileCategory | null => {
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
