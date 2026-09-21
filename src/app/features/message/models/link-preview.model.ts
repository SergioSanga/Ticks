export interface LinkPreview {
  readonly url: string;
  readonly title: string;
  readonly description: string;
  readonly image: string | null;
}

export type PreviewMode = 'expanded' | 'collapsed' | 'hidden';
