import { Injectable, inject } from '@angular/core';
import {
  HttpClient,
  HttpErrorResponse,
  HttpEvent,
  HttpEventType,
  HttpParams,
} from '@angular/common/http';
import { Observable, filter, map, scan } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants/api.endpoints';
import { FileItemDto, FileUploadProgress } from '../../../models/file.model';

type TrackedEvent = HttpEvent<FileItemDto> & {
  type: HttpEventType.UploadProgress | HttpEventType.Response;
};

@Injectable({ providedIn: 'root' })
export class FileService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  upload(workspaceId: string, file: File, parentId?: string): Observable<FileUploadProgress> {
    const body = new FormData();
    body.append('file', file, file.name);

    let params = new HttpParams().set('workspaceId', workspaceId);
    if (parentId) {
      params = params.set('parentId', parentId);
    }

    return this.http
      .post<FileItemDto>(`${this.baseUrl}${API_ENDPOINTS.FILES.UPLOAD}`, body, {
        params,
        reportProgress: true,
        observe: 'events',
      })
      .pipe(
        filter(
          (event): event is TrackedEvent =>
            event.type === HttpEventType.UploadProgress || event.type === HttpEventType.Response
        ),
        map(event => this.toProgress(event)),
        scan((previous, next) => ({ ...previous, ...next }))
      );
  }

  listByWorkspace(workspaceId: string): Observable<FileItemDto[]> {
    return this.http.get<FileItemDto[]>(
      `${this.baseUrl}${API_ENDPOINTS.FILES.BY_WORKSPACE.replace('{workspaceId}', workspaceId)}`
    );
  }

  getById(fileId: string): Observable<FileItemDto> {
    return this.http.get<FileItemDto>(
      `${this.baseUrl}${API_ENDPOINTS.FILES.BY_ID.replace('{fileId}', fileId)}`
    );
  }

  getDownloadBlob(fileId: string): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}${API_ENDPOINTS.FILES.DOWNLOAD.replace('{fileId}', fileId)}`,
      { responseType: 'blob' }
    );
  }

  getContent(fileId: string): Observable<Blob> {
    return this.http.get(
      `${this.baseUrl}${API_ENDPOINTS.FILES.CONTENT.replace('{fileId}', fileId)}`,
      { responseType: 'blob' }
    );
  }

  delete(fileId: string): Observable<void> {
    return this.http.delete<void>(
      `${this.baseUrl}${API_ENDPOINTS.FILES.BY_ID.replace('{fileId}', fileId)}`
    );
  }

  private toProgress(event: TrackedEvent): FileUploadProgress {
    if (event.type === HttpEventType.UploadProgress) {
      return {
        percent: event.total ? Math.round((event.loaded / event.total) * 100) : 0,
        item: null,
      };
    }
    return { percent: 100, item: event.body };
  }
}

export const toUploadErrorMessage = (error: unknown): string =>
  error instanceof HttpErrorResponse ? (error.error?.message ?? error.message) : String(error);
