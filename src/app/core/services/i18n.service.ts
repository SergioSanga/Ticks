import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject } from 'rxjs';
import { tap } from 'rxjs/operators';

export type Language = 'en' | 'es';

type TranslationNode = string | { readonly [key: string]: TranslationNode };

interface Translations {
  readonly [key: string]: TranslationNode;
}

@Injectable({
  providedIn: 'root',
})
export class I18nService {
  private currentLang = signal<Language>(this.getStoredLanguage());
  private translations = signal<Translations>({});
  private translationsSubject = new BehaviorSubject<Translations>({});

  readonly currentLanguage = this.currentLang.asReadonly();
  readonly translations$ = this.translationsSubject.asObservable();

  constructor(private http: HttpClient) {
    this.loadTranslations(this.getStoredLanguage());
  }

  setLanguage(lang: Language): void {
    this.currentLang.set(lang);
    this.loadTranslations(lang);
    this.storeLanguage(lang);
  }

  translate(key: string): string {
    let node: TranslationNode | undefined = this.translations();
    for (const segment of key.split('.')) {
      node = node && typeof node === 'object' ? node[segment] : undefined;
    }
    return typeof node === 'string' && node ? node : key;
  }

  private loadTranslations(lang: Language): void {
    this.http
      .get<Translations>(`/assets/i18n/${lang}.json`)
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
    const stored = localStorage.getItem('app_language');
    if (stored === 'en' || stored === 'es') {
      return stored;
    }
    return navigator.language.toLowerCase().startsWith('es') ? 'es' : 'en';
  }

  private storeLanguage(lang: Language): void {
    localStorage.setItem('app_language', lang);
  }
}
