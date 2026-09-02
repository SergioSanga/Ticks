import { signal } from '@angular/core';
import { UserStatus } from '../../models';

export class PresenceState {
  readonly currentStatus = signal<UserStatus>(UserStatus.OFFLINE);
  isTracking = false;
}
