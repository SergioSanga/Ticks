export type ResourceTone = 'pdf' | 'image' | 'document' | 'link';

export interface Resource {
  id: string;
  name: string;
  extension: string;
  meta: string;
  pinned?: boolean;
  tone: ResourceTone;
}
