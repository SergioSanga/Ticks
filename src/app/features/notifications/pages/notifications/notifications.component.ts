import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy } from '@angular/core';
import { NotificationFilter } from '../../models/notification.model';
import { NotificationsStore } from '../../store/notifications.store';
import { ButtonComponent } from '../../../../shared/components/button/button.component';
import { NotificationFiltersComponent } from '../../components/notification-filters/notification-filters.component';
import { NotificationGroupComponent } from '../../components/notification-group/notification-group.component';
import { NotificationsEmptyComponent } from '../../components/notifications-empty/notifications-empty.component';

@Component({
  selector: 'app-notifications',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule,
    ButtonComponent,
    NotificationFiltersComponent,
    NotificationGroupComponent,
    NotificationsEmptyComponent,
  ],
  templateUrl: './notifications.component.html',
  styleUrl: './notifications.component.scss',
})
export class NotificationsComponent implements OnInit {
  private readonly store = inject(NotificationsStore);

  readonly items = this.store.groupedItems;
  readonly counts = this.store.counts;
  readonly unreadCount = this.store.unreadCount;
  readonly activeFilter = this.store.activeFilter;

  ngOnInit(): void {
    void this.store.loadNotifications();
  }

  onFilterSelected(filter: NotificationFilter): void {
    this.store.setFilter(filter);
  }

  onMarkAllRead(): void {
    void this.store.markAllRead();
  }

  onMarkRead(id: string): void {
    void this.store.markAsRead(id);
  }

  emptyTitle(): string {
    if (this.activeFilter() === NotificationFilter.Unread) return '¡Todo al día!';
    if (this.activeFilter() === NotificationFilter.Mentions) return 'Sin menciones';
    if (this.activeFilter() === NotificationFilter.Tasks) return 'Sin tareas';
    return 'Sin notificaciones';
  }

  emptyDesc(): string {
    if (this.activeFilter() === NotificationFilter.Unread)
      return 'No tienes notificaciones sin leer.';
    if (this.activeFilter() === NotificationFilter.Mentions) return 'Nadie te ha mencionado aún.';
    if (this.activeFilter() === NotificationFilter.Tasks) return 'No tienes tareas asignadas.';
    return 'No tienes notificaciones en esta categoría.';
  }
}
