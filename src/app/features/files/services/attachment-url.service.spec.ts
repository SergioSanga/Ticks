import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { AttachmentUrlService } from './attachment-url.service';
import { FileService } from './file.service';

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
    let resolved: string | null = 'unset';
    service.resolve('file-1').subscribe(url => (resolved = url));

    const request = httpMock.expectOne(r => r.url.endsWith('/files/file-1/content'));
    expect(request.request.method).toBe('GET');
    expect(request.request.responseType).toBe('blob');
    request.flush(blob());

    expect(createObjectUrl).toHaveBeenCalledTimes(1);
    expect(resolved).toBe('blob:mock-url');
  });

  it('serves the cached url without a second request', () => {
    service.resolve('file-1').subscribe();
    httpMock.expectOne(r => r.url.endsWith('/files/file-1/content')).flush(blob());

    let resolved: string | null = 'unset';
    service.resolve('file-1').subscribe(url => (resolved = url));

    httpMock.expectNone(r => r.url.endsWith('/files/file-1/content'));
    expect(resolved).toBe('blob:mock-url');
    expect(createObjectUrl).toHaveBeenCalledTimes(1);
  });

  it('shares one request between concurrent callers', () => {
    const resolved: (string | null)[] = [];
    service.resolve('file-1').subscribe(url => resolved.push(url));
    service.resolve('file-1').subscribe(url => resolved.push(url));

    httpMock.expectOne(r => r.url.endsWith('/files/file-1/content')).flush(blob());

    expect(createObjectUrl).toHaveBeenCalledTimes(1);
    expect(resolved).toEqual(['blob:mock-url', 'blob:mock-url']);
  });

  it('retries after a failed lookup instead of caching the failure', () => {
    service.resolve('file-1').subscribe({ error: () => undefined });
    httpMock
      .expectOne(r => r.url.endsWith('/files/file-1/content'))
      .flush(new Blob(['boom']), { status: 500, statusText: 'Server Error' });

    let resolved: string | null = 'unset';
    service.resolve('file-1').subscribe(url => (resolved = url));
    httpMock.expectOne(r => r.url.endsWith('/files/file-1/content')).flush(blob());

    expect(resolved).toBe('blob:mock-url');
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
