import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, finalize, map, of, shareReplay } from 'rxjs';
import { AttachmentUrl } from '../../../models';
import { FileService } from './file.service';

const MAX_CACHED_URLS = 200;
const GONE_STATUSES: readonly number[] = [404, 410];

const MISSING: AttachmentUrl = { url: null, status: 'missing' };
const FAILED: AttachmentUrl = { url: null, status: 'failed' };

interface CachedObjectUrl {
  readonly value: AttachmentUrl;
  readonly createdAt: number;
}

const isGone = (error: unknown): boolean =>
  error instanceof HttpErrorResponse && GONE_STATUSES.includes(error.status);

@Injectable({ providedIn: 'root' })
export class AttachmentUrlService {
  private readonly fileService = inject(FileService);
  private readonly cache = new Map<string, CachedObjectUrl>();
  private readonly inFlight = new Map<string, Observable<AttachmentUrl>>();

  resolve(fileItemId: string): Observable<AttachmentUrl> {
    const cached = this.cache.get(fileItemId);
    if (cached) {
      return of(cached.value);
    }

    const pending = this.inFlight.get(fileItemId);
    if (pending) {
      return pending;
    }

    const request = this.fileService.getContent(fileItemId).pipe(
      map(blob => {
        const value: AttachmentUrl = { url: URL.createObjectURL(blob), status: 'ready' };
        this.cache.set(fileItemId, { value, createdAt: Date.now() });
        this.evictIfNeeded();
        return value;
      }),
      catchError((error: unknown) => of(isGone(error) ? MISSING : FAILED)),
      finalize(() => this.inFlight.delete(fileItemId)),
      shareReplay({ bufferSize: 1, refCount: false })
    );

    this.inFlight.set(fileItemId, request);
    return request;
  }

  invalidate(fileItemId: string): void {
    const cached = this.cache.get(fileItemId);
    if (cached?.value.url) {
      URL.revokeObjectURL(cached.value.url);
    }
    this.cache.delete(fileItemId);
    this.inFlight.delete(fileItemId);
  }

  private evictIfNeeded(): void {
    if (this.cache.size <= MAX_CACHED_URLS) {
      return;
    }
    const oldest = this.cache.entries().next().value;
    if (oldest) {
      const [oldestId, oldestEntry] = oldest as [string, CachedObjectUrl];
      if (oldestEntry.value.url) {
        URL.revokeObjectURL(oldestEntry.value.url);
      }
      this.cache.delete(oldestId);
    }
  }
}
