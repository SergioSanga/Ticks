import { Injectable, inject } from '@angular/core';
import { Observable, finalize, map, of, shareReplay, tap } from 'rxjs';
import { FileService } from './file.service';

const PRESIGNED_TTL_MS = 60 * 60 * 1000;
const REFRESH_MARGIN_MS = 5 * 60 * 1000;

interface CachedUrl {
  readonly url: string | null;
  readonly expiresAt: number;
}

@Injectable({ providedIn: 'root' })
export class AttachmentUrlService {
  private readonly fileService = inject(FileService);
  private readonly cache = new Map<string, CachedUrl>();
  private readonly inFlight = new Map<string, Observable<string | null>>();

  resolve(fileItemId: string): Observable<string | null> {
    const cached = this.cache.get(fileItemId);
    if (cached && cached.expiresAt > Date.now()) {
      return of(cached.url);
    }

    const pending = this.inFlight.get(fileItemId);
    if (pending) {
      return pending;
    }

    const request = this.fileService.getById(fileItemId).pipe(
      map(item => item.url),
      tap(url =>
        this.cache.set(fileItemId, {
          url,
          expiresAt: Date.now() + PRESIGNED_TTL_MS - REFRESH_MARGIN_MS,
        })
      ),
      finalize(() => this.inFlight.delete(fileItemId)),
      shareReplay({ bufferSize: 1, refCount: false })
    );

    this.inFlight.set(fileItemId, request);
    return request;
  }

  prime(items: readonly { readonly id: string; readonly url: string | null }[]): void {
    const expiresAt = Date.now() + PRESIGNED_TTL_MS - REFRESH_MARGIN_MS;
    for (const item of items) {
      this.cache.set(item.id, { url: item.url, expiresAt });
    }
  }

  invalidate(fileItemId: string): void {
    this.cache.delete(fileItemId);
    this.inFlight.delete(fileItemId);
  }
}
