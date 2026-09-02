import { Injectable, computed, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class BreakpointService {
  private readonly width = signal(typeof window !== 'undefined' ? window.innerWidth : 1024);

  private readonly query = signal(
    typeof window !== 'undefined' ? window.matchMedia('(max-width: 768px)').matches : false
  );

  readonly isMobile = computed(() => this.query());

  constructor() {
    if (typeof window === 'undefined') {
      return;
    }
    const media = window.matchMedia('(max-width: 768px)');
    const handler = (event: MediaQueryListEvent): void => {
      this.query.set(event.matches);
    };
    media.addEventListener('change', handler);
    window.addEventListener('resize', () => {
      this.width.set(window.innerWidth);
    });
  }
}
