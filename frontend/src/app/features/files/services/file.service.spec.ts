import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { HttpEventType, provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { FileService } from './file.service';
import { FileItemDto, FileItemType, FileUploadProgress } from '../../../models';
import { firstValueFrom } from 'rxjs';

const item: FileItemDto = {
  id: 'file-1',
  workspaceId: 'workspace-1',
  parentId: null,
  type: FileItemType.File,
  name: 'photo.png',
  createdBy: 'user-1',
  favorite: false,
  fileSize: 2048,
  mimeType: 'image/png',
  url: 'https://storage.local/photo.png?signature=abc',
};

describe('FileService', () => {
  let service: FileService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [FileService, provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(FileService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('posts multipart data with the workspace id', () => {
    const file = new File(['x'], 'photo.png', { type: 'image/png' });
    service.upload('workspace-1', file).subscribe();

    const request = httpMock.expectOne(r => r.url.endsWith('/files/upload'));
    expect(request.request.method).toBe('POST');
    expect(request.request.params.get('workspaceId')).toBe('workspace-1');
    expect(request.request.body instanceof FormData).toBe(true);
    request.flush(item);
  });

  it('reports upload percentage and then the created item', () => {
    const file = new File(['x'], 'photo.png', { type: 'image/png' });
    const emitted: FileUploadProgress[] = [];
    service.upload('workspace-1', file).subscribe(progress => emitted.push(progress));

    const request = httpMock.expectOne(r => r.url.endsWith('/files/upload'));
    request.event({ type: HttpEventType.UploadProgress, loaded: 512, total: 2048 });
    request.flush(item);

    expect(emitted.map(p => p.percent)).toEqual([25, 100]);
    expect(emitted[0].item).toBeNull();
    expect(emitted[1].item).toEqual(item);
  });

  it('ignores events that carry no upload progress', () => {
    const file = new File(['x'], 'doc.pdf', { type: 'application/pdf' });
    const emitted: FileUploadProgress[] = [];
    service.upload('workspace-1', file).subscribe(progress => emitted.push(progress));

    const request = httpMock.expectOne(r => r.url.endsWith('/files/upload'));
    request.event({ type: HttpEventType.UploadProgress, loaded: 1024, total: 2048 });
    request.event({ type: HttpEventType.ResponseHeader } as never);
    request.flush(item);

    expect(emitted.map(p => p.percent)).toEqual([50, 100]);
  });

  it('reports zero percent when the total size is unknown', () => {
    const file = new File(['x'], 'doc.pdf', { type: 'application/pdf' });
    const emitted: FileUploadProgress[] = [];
    service.upload('workspace-1', file).subscribe(progress => emitted.push(progress));

    const request = httpMock.expectOne(r => r.url.endsWith('/files/upload'));
    request.event({ type: HttpEventType.UploadProgress, loaded: 1024 });
    request.flush(item);

    expect(emitted[0].percent).toBe(0);
  });

  it('sends the parent folder when provided', () => {
    const file = new File(['x'], 'photo.png', { type: 'image/png' });
    service.upload('workspace-1', file, 'folder-9').subscribe();

    const request = httpMock.expectOne(r => r.url.endsWith('/files/upload'));
    expect(request.request.params.get('parentId')).toBe('folder-9');
    request.flush(item);
  });

  it('deletes a file by id', () => {
    service.delete('file-1').subscribe();

    const request = httpMock.expectOne(r => r.url.endsWith('/files/file-1'));
    expect(request.request.method).toBe('DELETE');
    request.flush(null);
  });

  it('fetches file content as a blob', async () => {
    const contentPromise = firstValueFrom(service.getContent('file-1'));

    const request = httpMock.expectOne(r => r.url.endsWith('/files/file-1/content'));
    expect(request.request.method).toBe('GET');
    expect(request.request.responseType).toBe('blob');
    request.flush(new Blob(['image'], { type: 'image/png' }));

    await expect(contentPromise).resolves.toHaveProperty('type', 'image/png');
  });

  it('fetches a download stream as a blob', () => {
    service.getDownloadBlob('file-1').subscribe();

    const request = httpMock.expectOne(r => r.url.endsWith('/files/file-1/download'));
    expect(request.request.method).toBe('GET');
    expect(request.request.responseType).toBe('blob');
    request.flush(new Blob(['data']));
  });
});
