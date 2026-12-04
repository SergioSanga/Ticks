import { DestroyRef } from '@angular/core';
import { UserStatus } from '../../models';
import { PresenceState } from './presence.state';
import { PresenceInactivityTimer } from './presence.inactivity-timer';

const ACTIVITY_EVENTS = ['mousemove', 'keydown', 'click', 'scroll', 'touchstart'] as const;

export class PresenceActivityListeners {
  constructor(
    private readonly state: PresenceState,
    private readonly timer: PresenceInactivityTimer,
    private readonly destroyRef: DestroyRef
  ) {
    this.watchActivity();
    this.watchVisibility();
    this.watchBeforeUnload();
  }

  private watchActivity(): void {
    const onActivity = () => this.handleActivity();

    for (const event of ACTIVITY_EVENTS) {
      window.addEventListener(event, onActivity, { passive: true });
    }

    this.destroyRef.onDestroy(() => {
      for (const event of ACTIVITY_EVENTS) {
        window.removeEventListener(event, onActivity);
      }
    });
  }

  private watchVisibility(): void {
    const onChange = () => {
      if (document.hidden) {
        this.state.currentStatus.set(UserStatus.AWAY);
        this.timer.clear();
      } else {
        this.state.currentStatus.set(UserStatus.ONLINE);
        this.timer.start();
      }
    };

    document.addEventListener('visibilitychange', onChange);

    this.destroyRef.onDestroy(() => {
      document.removeEventListener('visibilitychange', onChange);
    });
  }

  private watchBeforeUnload(): void {
    const onUnload = () => this.state.currentStatus.set(UserStatus.OFFLINE);

    window.addEventListener('beforeunload', onUnload);

    this.destroyRef.onDestroy(() => {
      window.removeEventListener('beforeunload', onUnload);
    });
  }

  private handleActivity(): void {
    if (!this.state.isTracking) return;

    this.timer.start();

    if (this.state.currentStatus() === UserStatus.AWAY) {
      this.state.currentStatus.set(UserStatus.ONLINE);
    }
  }
}
