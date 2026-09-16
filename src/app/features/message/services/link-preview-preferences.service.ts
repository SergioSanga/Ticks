import { Injectable, signal } from '@angular/core';
import { StorageUtils } from '../../../utils/storage.utils';
import { PreviewMode } from '../models/link-preview.model';

const STORAGE_KEY = 'message_link_preview_preferences';

@Injectable({ providedIn: 'root' })
export class LinkPreviewPreferencesService {
  private readonly preferences = signal<Record<string, PreviewMode>>(this.read());

  mode(key: string): PreviewMode {
    return this.preferences()[key] ?? 'expanded';
  }

  setMode(key: string, mode: PreviewMode): void {
    const entries = Object.entries(this.preferences()).filter(([existing]) => existing !== key);
    const next = Object.fromEntries([...entries.slice(-499), [key, mode]]);
    this.preferences.set(next);
    StorageUtils.set(STORAGE_KEY, next);
  }

  private read(): Record<string, PreviewMode> {
    const stored = StorageUtils.get<unknown>(STORAGE_KEY);
    if (!stored || typeof stored !== 'object' || Array.isArray(stored)) return {};
    return Object.fromEntries(
      Object.entries(stored)
        .filter(([, value]) => value === 'expanded' || value === 'collapsed' || value === 'hidden')
        .slice(-500)
    );
  }
}
