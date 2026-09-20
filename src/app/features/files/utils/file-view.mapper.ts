import { FileEntry, FolderEntry } from '../../../models';
import { FileUtils } from '../../../utils';
import { TableRow } from '../../../shared/components/table/table.model';
import { FileCard, FolderCard } from '../models/file-view.model';
import { extensionBadgeOf } from './file-classify.util';

const shortDate = (iso: string): string =>
  new Date(iso).toLocaleDateString(undefined, { day: 'numeric', month: 'short' });

export const toFolderCards = (
  folders: readonly FolderEntry[],
  files: readonly FileEntry[]
): FolderCard[] =>
  folders.map(folder => ({
    id: folder.id,
    name: folder.name,
    fileCount: files.filter(file => file.parentId === folder.id).length,
  }));

export const toFileCards = (files: readonly FileEntry[]): FileCard[] =>
  files.map(file => ({
    id: file.id,
    name: file.name,
    size: FileUtils.formatSize(file.fileSize),
    date: shortDate(file.createdAt),
    tone: FileUtils.toneFor(file.mimeType),
    extension: FileUtils.extensionFor(file.name),
    isImage: FileUtils.isImage(file.mimeType),
    favorite: file.favorite,
    previewUrl: file.url,
  }));

export const toTableRows = (
  files: readonly FileEntry[],
  selectedId: string | null
): TableRow[] =>
  files.map(file => ({
    id: file.id,
    selected: file.id === selectedId,
    cells: [
      { kind: 'file', ext: extensionBadgeOf(file.name), name: file.name },
      { kind: 'text', value: FileUtils.extensionFor(file.name), muted: true },
      { kind: 'text', value: FileUtils.formatSize(file.fileSize) },
      { kind: 'text', value: shortDate(file.createdAt), muted: true },
    ],
  }));

export const toTotalLabel = (files: readonly FileEntry[]): string => {
  const count = files.length;
  const bytes = files.reduce((sum, file) => sum + file.fileSize, 0);
  return `${count} ${count === 1 ? 'archivo' : 'archivos'} · ${FileUtils.formatSize(bytes)} usados`;
};
