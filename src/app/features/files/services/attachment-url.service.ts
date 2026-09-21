import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, finalize, map, of, shareReplay, switchMap, tap } from 'rxjs';
import { AttachmentUrl } from '../../../models';
import { FileService } from './file.service';

const PRESIGNED_TTL_MS = 60 * 60 * 1000;
const REFRESH_MARGIN_MS = 5 * 60 * 1000;
const GONE_STATUSES: readonly number[] = [404, 410];

const MISSING: AttachmentUrl = { url: null, status: 'missing' };
const FAILED: AttachmentUrl = { url: null, status: 'failed' };

interface CachedUrl {
  readonly value: AttachmentUrl;
  readonly expiresAt: number;
}

const isGone = (error: unknown): boolean =>
  error instanceof HttpErrorResponse && GONE_STATUSES.includes(error.status);

@Injectable({ providedIn: 'root' })
export class AttachmentUrlService {
  private readonly fileService = inject(FileService);
  private readonly cache = new Map<string, CachedUrl>();
  private readonly inFlight = new Map<string, Observable<AttachmentUrl>>();

  resolve(fileItemId: string): Observable<AttachmentUrl> {
    const cached = this.cache.get(fileItemId);
    if (cached && cached.expiresAt > Date.now()) {
      return of(cached.value);
    }

    const pending = this.inFlight.get(fileItemId);
    if (pending) {
      return pending;
    }

    const request = this.fileService.getById(fileItemId).pipe(
      switchMap(item => (item.url ? of(item.url) : this.fileService.getDownloadUrl(fileItemId))),
      map(url => (url ? ({ url, status: 'ready' } as AttachmentUrl) : MISSING)),
      catchError((error: unknown) => of(isGone(error) ? MISSING : FAILED)),
      tap(value => {
        if (value.status !== 'ready') return;
        this.cache.set(fileItemId, {
          value,
          expiresAt: Date.now() + PRESIGNED_TTL_MS - REFRESH_MARGIN_MS,
        });
      }),
      finalize(() => this.inFlight.delete(fileItemId)),
      shareReplay({ bufferSize: 1, refCount: false })
    );

    this.inFlight.set(fileItemId, request);
    return request;
  }

  invalidate(fileItemId: string): void {
    this.cache.delete(fileItemId);
    this.inFlight.delete(fileItemId);
  }
}
