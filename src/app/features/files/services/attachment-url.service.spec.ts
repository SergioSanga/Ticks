import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { AttachmentUrlService } from './attachment-url.service';
import { FileService } from './file.service';
import { FileItemDto, FileItemType } from '../../../models';

const item = (url: string | null): FileItemDto => ({
  id: 'file-1',
  workspaceId: 'workspace-1',
  parentId: null,
  type: FileItemType.File,
  name: 'photo.png',
  createdBy: 'user-1',
  favorite: false,
  fileSize: 2048,
  mimeType: 'image/png',
  url,
});

describe('AttachmentUrlService', () => {
  let service: AttachmentUrlService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        AttachmentUrlService,
        FileService,
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    service = TestBed.inject(AttachmentUrlService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    jest.restoreAllMocks();
  });

  it('resolves the presigned url for a file', () => {
    let resolved: string | null = 'unset';
    service.resolve('file-1').subscribe(url => (resolved = url));

    httpMock.expectOne(r => r.url.endsWith('/files/file-1')).flush(item('https://s3/photo.png'));

    expect(resolved).toBe('https://s3/photo.png');
  });

  it('serves the cached url without a second request', () => {
    service.resolve('file-1').subscribe();
    httpMock.expectOne(r => r.url.endsWith('/files/file-1')).flush(item('https://s3/photo.png'));

    let resolved: string | null = 'unset';
    service.resolve('file-1').subscribe(url => (resolved = url));

    httpMock.expectNone(r => r.url.endsWith('/files/file-1'));
    expect(resolved).toBe('https://s3/photo.png');
  });

  it('shares one request between concurrent callers', () => {
    const resolved: (string | null)[] = [];
    service.resolve('file-1').subscribe(url => resolved.push(url));
    service.resolve('file-1').subscribe(url => resolved.push(url));

    httpMock.expectOne(r => r.url.endsWith('/files/file-1')).flush(item('https://s3/photo.png'));

    expect(resolved).toEqual(['https://s3/photo.png', 'https://s3/photo.png']);
  });

  it('refetches after the cached entry expires', () => {
    service.resolve('file-1').subscribe();
    httpMock.expectOne(r => r.url.endsWith('/files/file-1')).flush(item('https://s3/old.png'));

    jest.spyOn(Date, 'now').mockReturnValue(Date.now() + 60 * 60 * 1000);

    let resolved: string | null = 'unset';
    service.resolve('file-1').subscribe(url => (resolved = url));
    httpMock.expectOne(r => r.url.endsWith('/files/file-1')).flush(item('https://s3/new.png'));

    expect(resolved).toBe('https://s3/new.png');
  });

  it('retries after a failed lookup instead of caching the failure', () => {
    service.resolve('file-1').subscribe({ error: () => undefined });
    httpMock
      .expectOne(r => r.url.endsWith('/files/file-1'))
      .flush('boom', { status: 500, statusText: 'Server Error' });

    let resolved: string | null = 'unset';
    service.resolve('file-1').subscribe(url => (resolved = url));
    httpMock.expectOne(r => r.url.endsWith('/files/file-1')).flush(item('https://s3/photo.png'));

    expect(resolved).toBe('https://s3/photo.png');
  });
});
