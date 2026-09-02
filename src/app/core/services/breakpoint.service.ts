import { Injectable, computed, signal } from '@angular/core';

const BREAKPOINT_MD = '(max-width: 48rem)';

@Injectable({ providedIn: 'root' })
export class BreakpointService {
  private readonly width = signal(typeof window !== 'undefined' ? window.innerWidth : 1024);

  private readonly query = signal(
    typeof window !== 'undefined' ? window.matchMedia(BREAKPOINT_MD).matches : false
  );

  readonly isMobile = computed(() => this.query());

  constructor() {
    if (typeof window === 'undefined') {
      return;
    }
    const media = window.matchMedia(BREAKPOINT_MD);
    const handler = (event: MediaQueryListEvent): void => {
      this.query.set(event.matches);
    };
    media.addEventListener('change', handler);
    window.addEventListener('resize', () => {
      this.width.set(window.innerWidth);
    });
  }
}
