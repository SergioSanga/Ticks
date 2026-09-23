import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { AttachmentUrlService } from './attachment-url.service';
import { FileService } from './file.service';
import { AttachmentUrl } from '../../../models';

const blob = (): Blob => new Blob(['image'], { type: 'image/png' });

describe('AttachmentUrlService', () => {
  let service: AttachmentUrlService;
  let httpMock: HttpTestingController;
  let createObjectUrl: jest.Mock;
  let revokeObjectUrl: jest.Mock;

  beforeEach(() => {
    createObjectUrl = jest.fn(() => 'blob:mock-url');
    revokeObjectUrl = jest.fn();
    URL.createObjectURL = createObjectUrl;
    URL.revokeObjectURL = revokeObjectUrl;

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
    createObjectUrl.mockClear();
    revokeObjectUrl.mockClear();
  });

  it('fetches the file content as a blob and returns an object url', () => {
    let resolved: AttachmentUrl | 'unset' = 'unset';
    service.resolve('file-1').subscribe(value => (resolved = value));

    const request = httpMock.expectOne(r => r.url.endsWith('/files/file-1/content'));
    expect(request.request.method).toBe('GET');
    expect(request.request.responseType).toBe('blob');
    request.flush(blob());

    expect(createObjectUrl).toHaveBeenCalledTimes(1);
    expect(resolved).toEqual({ url: 'blob:mock-url', status: 'ready' });
  });

  it('serves the cached url without a second request', () => {
    service.resolve('file-1').subscribe();
    httpMock.expectOne(r => r.url.endsWith('/files/file-1/content')).flush(blob());

    let resolved: AttachmentUrl | 'unset' = 'unset';
    service.resolve('file-1').subscribe(value => (resolved = value));

    httpMock.expectNone(r => r.url.endsWith('/files/file-1/content'));
    expect(resolved).toEqual({ url: 'blob:mock-url', status: 'ready' });
    expect(createObjectUrl).toHaveBeenCalledTimes(1);
  });

  it('shares one request between concurrent callers', () => {
    const resolved: AttachmentUrl[] = [];
    service.resolve('file-1').subscribe(value => resolved.push(value));
    service.resolve('file-1').subscribe(value => resolved.push(value));

    httpMock.expectOne(r => r.url.endsWith('/files/file-1/content')).flush(blob());

    expect(createObjectUrl).toHaveBeenCalledTimes(1);
    expect(resolved).toEqual([
      { url: 'blob:mock-url', status: 'ready' },
      { url: 'blob:mock-url', status: 'ready' },
    ]);
  });

  it('retries after a failed lookup instead of caching the failure', () => {
    service.resolve('file-1').subscribe({ error: () => undefined });
    httpMock
      .expectOne(r => r.url.endsWith('/files/file-1/content'))
      .flush(new Blob(['boom']), { status: 500, statusText: 'Server Error' });

    let resolved: AttachmentUrl | 'unset' = 'unset';
    service.resolve('file-1').subscribe(value => (resolved = value));
    httpMock.expectOne(r => r.url.endsWith('/files/file-1/content')).flush(blob());

    expect(resolved).toEqual({ url: 'blob:mock-url', status: 'ready' });
  });

  it('evicts the oldest cached url once the cap is exceeded', () => {
    createObjectUrl.mockImplementation(() => 'blob:mock-url');

    for (let i = 0; i < 201; i += 1) {
      service.resolve(`file-${i}`).subscribe();
      httpMock.expectOne(r => r.url.endsWith(`/files/file-${i}/content`)).flush(blob());
    }

    expect(createObjectUrl).toHaveBeenCalledTimes(201);
    expect(revokeObjectUrl).toHaveBeenCalledTimes(1);
    expect(revokeObjectUrl).toHaveBeenCalledWith('blob:mock-url');
  });
});
