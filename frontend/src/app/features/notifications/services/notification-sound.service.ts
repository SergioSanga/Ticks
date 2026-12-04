import { Injectable, OnDestroy, inject, signal } from '@angular/core';
import { toObservable } from '@angular/core/rxjs-interop';
import { Subscription, catchError, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { NotificationPreferencesService } from '../../settings/services/notification-preferences.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';

const TICKS = [
  { from: 2400, to: 1500 },
  { from: 3000, to: 1900 },
];
const TICK_GAP_SECONDS = 0.09;
const TICK_DURATION_SECONDS = 0.045;
const PEAK_VOLUME = 0.22;
const MIN_INTERVAL_MS = 800;
const UNLOCK_EVENTS = ['pointerdown', 'keydown'] as const;

@Injectable({ providedIn: 'root' })
export class NotificationSoundService implements OnDestroy {
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly preferencesService = inject(NotificationPreferencesService);

  private readonly enabledState = signal(true);
  readonly enabled = this.enabledState.asReadonly();

  private audioContext: AudioContext | null = null;
  private readonly preferenceSubscription: Subscription;
  private unlockListenersAttached = false;
  private lastPlayedAt = 0;

  constructor() {
    this.preferenceSubscription = toObservable(this.workspaceStore.selectedWorkspace)
      .pipe(
        map(workspace => workspace?.id ?? null),
        distinctUntilChanged(),
        switchMap(workspaceId => {
          if (!workspaceId) return of(null);
          return this.preferencesService
            .getPreference(workspaceId)
            .pipe(catchError(() => of(null)));
        })
      )
      .subscribe(preference => {
        if (preference) this.enabledState.set(preference.soundEnabled);
      });
    this.attachUnlockListeners();
  }

  play(): void {
    if (!this.enabledState()) return;
    const now = Date.now();
    if (now - this.lastPlayedAt < MIN_INTERVAL_MS) return;
    this.lastPlayedAt = now;
    try {
      const context = this.ensureAudioContext();
      if (!context) return;
      if (context.state === 'running') {
        this.tick(context);
        return;
      }
      void context
        .resume()
        .then(() => {
          if (context.state === 'running') this.tick(context);
        })
        .catch(() => undefined);
    } catch {
      return;
    }
  }

  setEnabled(enabled: boolean): void {
    this.enabledState.set(enabled);
  }

  ngOnDestroy(): void {
    this.preferenceSubscription.unsubscribe();
    this.detachUnlockListeners();
    void this.audioContext?.close().catch(() => undefined);
    this.audioContext = null;
  }

  private unlock = (): void => {
    let context: AudioContext | null = null;
    try {
      context = this.ensureAudioContext();
    } catch {
      this.detachUnlockListeners();
      return;
    }
    if (!context) {
      this.detachUnlockListeners();
      return;
    }
    if (context.state === 'running') {
      this.detachUnlockListeners();
      return;
    }
    void context
      .resume()
      .then(() => {
        if (context?.state === 'running') this.detachUnlockListeners();
      })
      .catch(() => undefined);
  };

  private attachUnlockListeners(): void {
    if (this.unlockListenersAttached) return;
    UNLOCK_EVENTS.forEach(event => window.addEventListener(event, this.unlock));
    this.unlockListenersAttached = true;
  }

  private detachUnlockListeners(): void {
    if (!this.unlockListenersAttached) return;
    UNLOCK_EVENTS.forEach(event => window.removeEventListener(event, this.unlock));
    this.unlockListenersAttached = false;
  }

  private ensureAudioContext(): AudioContext | null {
    if (!this.audioContext) {
      const ctor =
        window.AudioContext ??
        (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
      if (!ctor) return null;
      this.audioContext = new ctor();
    }
    return this.audioContext;
  }

  private tick(context: AudioContext): void {
    const startedAt = context.currentTime;
    TICKS.forEach(({ from, to }, index) => {
      const start = startedAt + index * TICK_GAP_SECONDS;
      const end = start + TICK_DURATION_SECONDS;
      const gain = context.createGain();
      gain.connect(context.destination);
      gain.gain.setValueAtTime(0.0001, start);
      gain.gain.exponentialRampToValueAtTime(PEAK_VOLUME, start + 0.003);
      gain.gain.exponentialRampToValueAtTime(0.0001, end);

      const oscillator = context.createOscillator();
      oscillator.type = 'triangle';
      oscillator.frequency.setValueAtTime(from, start);
      oscillator.frequency.exponentialRampToValueAtTime(to, end);
      oscillator.connect(gain);
      oscillator.start(start);
      oscillator.stop(end + 0.01);
    });
  }
}
