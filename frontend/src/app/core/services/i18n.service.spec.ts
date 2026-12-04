import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { I18nService } from './i18n.service';

describe('I18nService', () => {
  const setBrowserLanguage = (lang: string): void => {
    Object.defineProperty(window.navigator, 'language', {
      configurable: true,
      get: () => lang,
    });
  };

  beforeEach(() => {
    localStorage.clear();
    setBrowserLanguage('en-US');
  });

  afterEach(() => {
    TestBed.inject(HttpTestingController).verify();
    localStorage.clear();
  });

  it('falls back to browser language when nothing is stored', () => {
    setBrowserLanguage('es-AR');
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    const service = TestBed.inject(I18nService);
    TestBed.inject(HttpTestingController).expectOne('/assets/i18n/es.json').flush({});

    expect(service.currentLanguage()).toBe('es');
  });

  it('defaults to english when the browser language is not spanish', () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    const service = TestBed.inject(I18nService);
    TestBed.inject(HttpTestingController).expectOne('/assets/i18n/en.json').flush({});

    expect(service.currentLanguage()).toBe('en');
  });

  it('keeps the stored language over the browser language', () => {
    localStorage.setItem('app_language', 'es');
    setBrowserLanguage('en-US');
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    const service = TestBed.inject(I18nService);
    TestBed.inject(HttpTestingController).expectOne('/assets/i18n/es.json').flush({});

    expect(service.currentLanguage()).toBe('es');
  });

  it('persists and applies the language chosen with setLanguage', () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    const service = TestBed.inject(I18nService);
    TestBed.inject(HttpTestingController).expectOne('/assets/i18n/en.json').flush({});

    service.setLanguage('es');
    expect(localStorage.getItem('app_language')).toBe('es');
    expect(service.currentLanguage()).toBe('es');

    TestBed.inject(HttpTestingController).expectOne('/assets/i18n/es.json').flush({});
  });
});
