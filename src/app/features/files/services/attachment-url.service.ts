import { Injectable, inject } from '@angular/core';
import { Observable, finalize, map, of, shareReplay } from 'rxjs';
import { FileService } from './file.service';

const MAX_CACHED_URLS = 200;

interface CachedObjectUrl {
  readonly url: string;
  readonly createdAt: number;
}

@Injectable({ providedIn: 'root' })
export class AttachmentUrlService {
  private readonly fileService = inject(FileService);
  private readonly cache = new Map<string, CachedObjectUrl>();
  private readonly inFlight = new Map<string, Observable<string | null>>();

  resolve(fileItemId: string): Observable<string | null> {
    const cached = this.cache.get(fileItemId);
    if (cached) {
      return of(cached.url);
    }

    const pending = this.inFlight.get(fileItemId);
    if (pending) {
      return pending;
    }

    const request = this.fileService.getContent(fileItemId).pipe(
      map(blob => {
        const objectUrl = URL.createObjectURL(blob);
        this.cache.set(fileItemId, { url: objectUrl, createdAt: Date.now() });
        this.evictIfNeeded();
        return objectUrl;
      }),
      finalize(() => this.inFlight.delete(fileItemId)),
      shareReplay({ bufferSize: 1, refCount: false })
    );

    this.inFlight.set(fileItemId, request);
    return request;
  }

  private evictIfNeeded(): void {
    if (this.cache.size <= MAX_CACHED_URLS) {
      return;
    }
    const oldest = this.cache.entries().next().value;
    if (oldest) {
      const [oldestId, oldestEntry] = oldest as [string, CachedObjectUrl];
      URL.revokeObjectURL(oldestEntry.url);
      this.cache.delete(oldestId);
    }
  }
}
