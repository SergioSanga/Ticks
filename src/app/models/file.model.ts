export enum FileItemType {
  File = 'FILE',
  Folder = 'FOLDER',
}

export interface FileItemDto {
  readonly id: string;
  readonly workspaceId: string;
  readonly parentId: string | null;
  readonly type: FileItemType;
  readonly name: string;
  readonly createdBy: string;
  readonly favorite: boolean;
  readonly fileSize: number | null;
  readonly mimeType: string | null;
  readonly url: string | null;
}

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
