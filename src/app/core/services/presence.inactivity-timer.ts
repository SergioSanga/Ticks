import { UserStatus } from '../../models';
import { PresenceState } from './presence.state';

const AWAY_AFTER_INACTIVITY_MS = 15 * 60 * 1000;

export class PresenceInactivityTimer {
  private timeoutId: ReturnType<typeof setTimeout> | null = null;

  constructor(private readonly state: PresenceState) {}

  start(): void {
    this.clear();
    this.timeoutId = setTimeout(() => {
      if (this.state.isTracking) {
        this.state.currentStatus.set(UserStatus.AWAY);
      }
    }, AWAY_AFTER_INACTIVITY_MS);
  }

  clear(): void {
    if (this.timeoutId === null) return;
    clearTimeout(this.timeoutId);
    this.timeoutId = null;
  }
}
