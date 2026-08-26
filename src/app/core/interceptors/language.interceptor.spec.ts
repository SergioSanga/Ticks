import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { languageInterceptor } from './language.interceptor';
import { I18nService } from '../services/i18n.service';

describe('languageInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;

  afterEach(() => {
    httpMock.verify();
  });

  it('adds accept-language es for api requests when spanish is active', () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([languageInterceptor])),
        provideHttpClientTesting(),
        {
          provide: I18nService,
          useValue: {
            currentLanguage: () => 'es',
          },
        },
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);

    http.get('/api/v1/workspaces').subscribe();

    const request = httpMock.expectOne('/api/v1/workspaces');
    expect(request.request.headers.get('Accept-Language')).toBe('es');
    request.flush([]);
  });

  it('defaults accept-language to en when no language is available', () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([languageInterceptor])),
        provideHttpClientTesting(),
        {
          provide: I18nService,
          useValue: {
            currentLanguage: () => undefined,
          },
        },
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);

    http.get('/api/v1/workspaces').subscribe();

    const request = httpMock.expectOne('/api/v1/workspaces');
    expect(request.request.headers.get('Accept-Language')).toBe('en');
    request.flush([]);
  });

  it('does not touch non-api requests', () => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([languageInterceptor])),
        provideHttpClientTesting(),
        {
          provide: I18nService,
          useValue: {
            currentLanguage: () => 'es',
          },
        },
      ],
    });

    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);

    http.get('/assets/i18n/es.json').subscribe();

    const request = httpMock.expectOne('/assets/i18n/es.json');
    expect(request.request.headers.has('Accept-Language')).toBe(false);
    request.flush({});
  });
});
