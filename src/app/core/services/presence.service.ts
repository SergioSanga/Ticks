import { Injectable, inject, DestroyRef } from '@angular/core';
import { UserStatus } from '../../models';
import { PresenceState } from './presence.state';
import { PresenceInactivityTimer } from './presence.inactivity-timer';
import { PresenceActivityListeners } from './presence.activity-listeners';

@Injectable({
  providedIn: 'root',
})
export class PresenceService {
  private readonly state = new PresenceState();
  private readonly timer = new PresenceInactivityTimer(this.state);

  readonly currentStatus = this.state.currentStatus.asReadonly();

  constructor() {
    const destroyRef = inject(DestroyRef);
    new PresenceActivityListeners(this.state, this.timer, destroyRef);
  }

  startTracking(): void {
    if (this.state.isTracking) return;
    this.state.isTracking = true;
    this.state.currentStatus.set(UserStatus.ONLINE);
    this.timer.start();
  }

  stopTracking(): void {
    this.state.isTracking = false;
    this.state.currentStatus.set(UserStatus.OFFLINE);
    this.timer.clear();
  }
}
