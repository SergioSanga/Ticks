export enum FileItemType {
  File = 'FILE',
  Folder = 'FOLDER',
}

interface FileItemBase {
  readonly id: string;
  readonly workspaceId: string;
  readonly parentId: string | null;
  readonly name: string;
  readonly createdBy: string;
  readonly favorite: boolean;
  readonly url: string | null;
  readonly createdAt: string;
  readonly updatedAt: string;
}

export interface FileEntry extends FileItemBase {
  readonly type: FileItemType.File;
  readonly fileSize: number;
  readonly mimeType: string;
  readonly thumbnailUrl: string | null;
  readonly category: string | null;
}

export interface FolderEntry extends FileItemBase {
  readonly type: FileItemType.Folder;
  readonly color: string | null;
  readonly icon: string | null;
}

export type FileItemDto = FileEntry | FolderEntry;

export const isFile = (item: FileItemDto): item is FileEntry => item.type === FileItemType.File;

export const isFolder = (item: FileItemDto): item is FolderEntry =>
  item.type === FileItemType.Folder;

export interface FileUploadProgress {
  readonly percent: number;
  readonly item: FileItemDto | null;
}

export interface PendingAttachment {
  readonly localId: string;
  readonly name: string;
  readonly size: number;
  readonly mimeType: string;
  readonly percent: number;
  readonly fileItemId: string | null;
  readonly error: string | null;
  readonly previewUrl: string | null;
}

export type AttachmentUrlStatus = 'ready' | 'missing' | 'failed';

export interface AttachmentUrl {
  readonly url: string | null;
  readonly status: AttachmentUrlStatus;
}
