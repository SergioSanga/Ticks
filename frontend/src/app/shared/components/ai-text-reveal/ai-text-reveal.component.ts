import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  effect,
  inject,
  input,
  output,
  signal,
} from '@angular/core';

@Component({
  selector: 'app-ai-text-reveal',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="syn-sr-only" aria-live="polite">{{ fullText() }}</span>
    <span class="ai-text-reveal__content" aria-hidden="true"
      >{{ visibleText() }}
      @if (isRevealing()) {
        <span class="ai-text-reveal__cursor">▍</span>
      }
    </span>
  `,
  styles: [
    `
      :host {
        display: inline;
      }
      .ai-text-reveal__cursor {
        display: inline-block;
        margin-left: 2px;
        color: var(--syn-pulse, #2563eb);
        font-weight: 700;
        animation: ai-cursor-blink 0.8s infinite;
      }
      @keyframes ai-cursor-blink {
        0%,
        100% {
          opacity: 1;
        }
        50% {
          opacity: 0;
        }
      }
      .syn-sr-only {
        position: absolute;
        width: 1px;
        height: 1px;
        padding: 0;
        margin: -1px;
        overflow: hidden;
        clip: rect(0, 0, 0, 0);
        white-space: nowrap;
        border: 0;
      }
    `,
  ],
})
export class AiTextRevealComponent {
  private readonly destroyRef = inject(DestroyRef);

  readonly fullText = input.required<string>();
  readonly stepMs = input<number>(45);

  readonly completed = output<void>();

  protected readonly visibleText = signal<string>('');
  protected readonly isRevealing = signal<boolean>(false);

  private timerId: ReturnType<typeof setTimeout> | null = null;

  constructor() {
    this.destroyRef.onDestroy(() => this.cancel());

    effect(
      () => {
        const text = this.fullText();
        this.startReveal(text);
      },
      { allowSignalWrites: true }
    );
  }

  private prefersReducedMotion(): boolean {
    if (typeof window === 'undefined' || !window.matchMedia) {
      return false;
    }
    return window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  }

  private cancel(): void {
    if (this.timerId !== null) {
      clearTimeout(this.timerId);
      this.timerId = null;
    }
    this.isRevealing.set(false);
  }

  private startReveal(text: string): void {
    this.cancel();

    if (!text) {
      this.visibleText.set('');
      return;
    }

    if (this.prefersReducedMotion()) {
      this.visibleText.set(text);
      this.isRevealing.set(false);
      this.completed.emit();
      return;
    }

    const words = text.split(/(\s+)/);
    let currentIndex = 0;
    let accumulated = '';
    this.visibleText.set('');
    this.isRevealing.set(true);

    const stepDelay = Math.max(20, Math.min(this.stepMs(), 80));

    const revealNext = () => {
      if (currentIndex >= words.length) {
        this.visibleText.set(text);
        this.isRevealing.set(false);
        this.timerId = null;
        this.completed.emit();
        return;
      }

      accumulated += words[currentIndex];
      currentIndex++;
      this.visibleText.set(accumulated);

      this.timerId = setTimeout(revealNext, stepDelay);
    };

    revealNext();
  }
}
