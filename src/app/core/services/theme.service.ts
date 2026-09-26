import { Injectable, signal } from '@angular/core';
import { STORAGE_KEYS } from '../constants/storage.keys';

export type Theme = 'light' | 'dark';

type ViewTransitionDocument = Document & {
  startViewTransition?: (update: () => void) => { ready: Promise<void> };
};

@Injectable({
  providedIn: 'root',
})
export class ThemeService {
  private readonly current = signal<Theme>(this.getStoredTheme());

  readonly theme = this.current.asReadonly();

  constructor() {
    this.apply(this.current());
  }

  toggle(event?: MouseEvent): void {
    const next: Theme = this.current() === 'dark' ? 'light' : 'dark';
    const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const doc = document as ViewTransitionDocument;

    if (!doc.startViewTransition || reduceMotion) {
      this.setTheme(next);
      return;
    }

    const x = event?.clientX ?? window.innerWidth / 2;
    const y = event?.clientY ?? window.innerHeight / 2;
    const endRadius = Math.hypot(
      Math.max(x, window.innerWidth - x),
      Math.max(y, window.innerHeight - y)
    );

    const transition = doc.startViewTransition(() => this.setTheme(next));

    void transition.ready.then(() => {
      document.documentElement.animate(
        {
          clipPath: [`circle(0px at ${x}px ${y}px)`, `circle(${endRadius}px at ${x}px ${y}px)`],
        },
        {
          duration: 500,
          easing: 'ease-in-out',
          pseudoElement: '::view-transition-new(root)',
        }
      );
    });
  }

  private setTheme(theme: Theme): void {
    this.current.set(theme);
    this.apply(theme);
    localStorage.setItem(STORAGE_KEYS.THEME, theme);
  }

  private apply(theme: Theme): void {
    document.documentElement.setAttribute('data-theme', theme);
  }

  private getStoredTheme(): Theme {
    return localStorage.getItem(STORAGE_KEYS.THEME) === 'light' ? 'light' : 'dark';
  }
}
