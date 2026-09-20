export enum FileFilter {
  All = 'all',
  Recent = 'recent',
  Starred = 'starred',
  Shared = 'shared',
  Mine = 'mine',
}

export enum FileCategory {
  Images = 'images',
  Documents = 'documents',
  Design = 'design',
  Videos = 'videos',
  Code = 'code',
}

export enum FileViewMode {
  Grid = 'grid',
  List = 'list',
}

export interface FileNavOption<T> {
  readonly id: T;
  readonly icon: string;
  readonly label: string;
}

export type FileNavItem<T> = FileNavOption<T> & {
  readonly count: number;
};

export interface FolderCard {
  readonly id: string;
  readonly name: string;
  readonly fileCount: number;
}

export interface FileCard {
  readonly id: string;
  readonly name: string;
  readonly size: string;
  readonly date: string;
  readonly tone: string;
  readonly extension: string;
  readonly isImage: boolean;
  readonly favorite: boolean;
  readonly previewUrl: string | null;
}

export interface FileCriteria {
  readonly folderId: string | null;
  readonly category: FileCategory | null;
  readonly search: string;
  readonly filter: FileFilter;
  readonly userId: string;
}

