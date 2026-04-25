import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, BehaviorSubject } from 'rxjs';
import { tap } from 'rxjs/operators';

export type Language = 'en' | 'es';

interface Translations {
  [key: string]: any;
}

@Injectable({
  providedIn: 'root'
})
export class I18nService {
  private currentLang = signal<Language>('en');
  private translations = signal<Translations>({});
  private translationsSubject = new BehaviorSubject<Translations>({});

  readonly currentLanguage = this.currentLang.asReadonly();
  readonly translations$ = this.translationsSubject.asObservable();

  constructor(private http: HttpClient) {
    this.loadTranslations(this.getStoredLanguage());
  }

  setLanguage(lang: Language): void {
    this.loadTranslations(lang);
    this.storeLanguage(lang);
  }

  translate(key: string): string {
    const keys = key.split('.');
    let value: any = this.translations();

    for (const k of keys) {
      value = value?.[k];
    }

    return value || key;
  }

  private loadTranslations(lang: Language): void {
    this.http.get<Translations>(`/assets/i18n/${lang}.json`)
      .pipe(
        tap(translations => {
          this.currentLang.set(lang);
          this.translations.set(translations);
          this.translationsSubject.next(translations);
        })
      )
      .subscribe();
  }

  private getStoredLanguage(): Language {
    const stored = localStorage.getItem('app_language') as Language;
    return stored || 'en';
  }

  private storeLanguage(lang: Language): void {
    localStorage.setItem('app_language', lang);
  }
}
