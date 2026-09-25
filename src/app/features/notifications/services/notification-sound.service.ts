import { Injectable, OnDestroy, inject, signal } from '@angular/core';
import { toObservable } from '@angular/core/rxjs-interop';
import { Subscription, catchError, distinctUntilChanged, map, of, switchMap } from 'rxjs';
import { NotificationPreferencesService } from '../../settings/services/notification-preferences.service';
import { WorkspaceStore } from '../../workspace/store/workspace.store';

const CHIME_NOTES = [659.25, 987.77];
const NOTE_OFFSET_SECONDS = 0.11;
const NOTE_DURATION_SECONDS = 0.3;
const PEAK_VOLUME = 0.15;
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
    try {
      const context = this.ensureAudioContext();
      if (!context) return;
      if (context.state === 'running') {
        this.chime(context);
        return;
      }
      void context
        .resume()
        .then(() => {
          if (context.state === 'running') this.chime(context);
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

  private chime(context: AudioContext): void {
    const startedAt = context.currentTime;
    CHIME_NOTES.forEach((frequency, index) => {
      const start = startedAt + index * NOTE_OFFSET_SECONDS;
      const gain = context.createGain();
      gain.connect(context.destination);
      gain.gain.setValueAtTime(0.0001, start);
      gain.gain.exponentialRampToValueAtTime(PEAK_VOLUME, start + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.0001, start + NOTE_DURATION_SECONDS);

      const oscillator = context.createOscillator();
      oscillator.type = 'sine';
      oscillator.frequency.setValueAtTime(frequency, start);
      oscillator.connect(gain);
      oscillator.start(start);
      oscillator.stop(start + NOTE_DURATION_SECONDS + 0.02);
    });
  }
}
