import { FileItemDto } from '../../../models';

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

export interface FileFilterItem {
  readonly id: FileFilter;
  readonly icon: string;
  readonly label: string;
}

export interface FileCategoryItem {
  readonly id: FileCategory;
  readonly icon: string;
  readonly label: string;
}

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
}

export interface WorkspaceFilesState {
  readonly loading: boolean;
  readonly error: string | null;
  readonly items: readonly FileItemDto[];
}
