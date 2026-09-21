export type ResourceTone =
  | 'pdf'
  | 'image'
  | 'media'
  | 'sheet'
  | 'doc'
  | 'archive'
  | 'document'
  | 'link'
  | 'default';

export interface Resource {
  id: string;
  name: string;
  extension: string;
  meta: string;
  pinned?: boolean;
  tone: ResourceTone;
}
