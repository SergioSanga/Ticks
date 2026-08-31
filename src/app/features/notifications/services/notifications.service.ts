import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import { mapBackendNotification } from '../models/notification.model';
import { BackendNotificationDto, Notification } from '../models/notification.model';

@Injectable({
  providedIn: 'root',
})
export class NotificationsService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  private buildUrl(path: string): string {
    return `${this.baseUrl}${path}`;
  }

  getNotifications(): Observable<Notification[]> {
    return this.http
      .get<BackendNotificationDto[]>(this.buildUrl(API_ENDPOINTS.NOTIFICATIONS.ROOT))
      .pipe(
        map(dtos => dtos.map(dto => mapBackendNotification(dto))),
        catchError(() => of([]))
      );
  }

  getUnreadCount(): Observable<number> {
    return this.http
      .get<{ count: number }>(this.buildUrl(API_ENDPOINTS.NOTIFICATIONS.UNREAD_COUNT))
      .pipe(
        map(response => response.count),
        catchError(() => of(0))
      );
  }

  markAsRead(id: string): Observable<void> {
    return this.http
      .patch<void>(this.buildUrl(`${API_ENDPOINTS.NOTIFICATIONS.MARK_READ}/${id}`), null)
      .pipe(catchError(() => of(undefined)));
  }

  markAllRead(): Observable<void> {
    return this.http
      .patch<void>(this.buildUrl(API_ENDPOINTS.NOTIFICATIONS.MARK_ALL_READ), null)
      .pipe(catchError(() => of(undefined)));
  }
}
