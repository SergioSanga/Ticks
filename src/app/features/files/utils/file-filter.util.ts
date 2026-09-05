import { FileEntry } from '../../../models';
import { FileCriteria, FileFilter } from '../models/file-view.model';
import { matchesCategory } from './file-classify.util';

const MS_PER_DAY = 86_400_000;
const RECENT_DAYS = 7;

const daysSince = (iso: string): number => (Date.now() - new Date(iso).getTime()) / MS_PER_DAY;

const FILTER_PREDICATES: Record<FileFilter, (file: FileEntry, userId: string) => boolean> = {
  [FileFilter.All]: () => true,
  [FileFilter.Starred]: file => file.favorite,
  [FileFilter.Mine]: (file, userId) => file.createdBy === userId,
  [FileFilter.Shared]: (file, userId) => file.createdBy !== userId,
  [FileFilter.Recent]: file => daysSince(file.createdAt) <= RECENT_DAYS,
};

export const matchesFilter = (file: FileEntry, filter: FileFilter, userId: string): boolean =>
  FILTER_PREDICATES[filter](file, userId);

const matchesFolder = (file: FileEntry, folderId: string | null): boolean =>
  !folderId || file.parentId === folderId;

const matchesSearch = (file: FileEntry, search: string): boolean =>
  !search || file.name.toLowerCase().includes(search);

export const filterFiles = (
  files: readonly FileEntry[],
  criteria: FileCriteria
): FileEntry[] => {
  const { folderId, category, search, filter, userId } = criteria;

  return files.filter(file => {
    if (!matchesFolder(file, folderId) || !matchesSearch(file, search)) {
      return false;
    }
    if (category) {
      return matchesCategory(file, category);
    }
    if (folderId) {
      return true;
    }
    return matchesFilter(file, filter, userId);
  });
};
