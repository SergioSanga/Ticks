import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, map } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { API_ENDPOINTS } from '../../../core/constants';
import {
  BackendNotificationDto,
  Notification,
  NotificationPage,
  mapBackendNotification,
} from '../models/notification.model';

export const NOTIFICATIONS_PAGE_SIZE = 50;

const toPage = (response: NotificationPage | BackendNotificationDto[]): NotificationPage =>
  Array.isArray(response)
    ? {
        content: response,
        totalElements: response.length,
        totalPages: 1,
        number: 0,
        size: response.length,
        last: true,
      }
    : response;

@Injectable({
  providedIn: 'root',
})
export class NotificationsService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  private buildUrl(path: string): string {
    return `${this.baseUrl}${path}`;
  }

  getNotifications(
    page = 0,
    size = NOTIFICATIONS_PAGE_SIZE
  ): Observable<{ items: Notification[]; page: NotificationPage }> {
    const params = new HttpParams()
      .set('page', String(page))
      .set('size', String(size))
      .set('sort', 'createdAt,desc');

    return this.http
      .get<
        NotificationPage | BackendNotificationDto[]
      >(this.buildUrl(API_ENDPOINTS.NOTIFICATIONS.ROOT), { params })
      .pipe(
        map(toPage),
        map(notificationPage => ({
          items: notificationPage.content.map(dto => mapBackendNotification(dto)),
          page: notificationPage,
        }))
      );
  }

  getUnreadCount(): Observable<number> {
    return this.http
      .get<{ count: number }>(this.buildUrl(API_ENDPOINTS.NOTIFICATIONS.UNREAD_COUNT))
      .pipe(map(response => response.count));
  }

  markAsRead(id: string): Observable<void> {
    const url = this.buildUrl(API_ENDPOINTS.NOTIFICATIONS.MARK_READ.replace('{id}', id));
    return this.http.patch<void>(url, null);
  }

  markAllRead(): Observable<void> {
    return this.http.patch<void>(this.buildUrl(API_ENDPOINTS.NOTIFICATIONS.MARK_ALL_READ), null);
  }
}
