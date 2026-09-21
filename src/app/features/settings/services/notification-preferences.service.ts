import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import {
  NotificationPreference,
  UpdateNotificationPreferenceRequest,
} from '../models/notification-preference.model';

@Injectable({ providedIn: 'root' })
export class NotificationPreferencesService {
  private readonly http = inject(HttpClient);

  getPreference(workspaceId: string): Observable<NotificationPreference> {
    return this.http.get<NotificationPreference>(this.preferenceUrl(workspaceId));
  }

  updatePreference(
    workspaceId: string,
    request: UpdateNotificationPreferenceRequest
  ): Observable<NotificationPreference> {
    return this.http.patch<NotificationPreference>(this.preferenceUrl(workspaceId), request);
  }

  private preferenceUrl(workspaceId: string): string {
    const path = API_ENDPOINTS.NOTIFICATIONS.PREFERENCES.replace('{workspaceId}', workspaceId);
    return `${environment.apiUrl}${path}`;
  }
}
