import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { NotificationCounts, NotificationFilter } from '../../models/notification.model';

@Component({
  selector: 'app-notification-filter-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './notification-filter-sidebar.component.html',
  styleUrl: './notification-filter-sidebar.component.scss',
  host: { class: 'notification-sidebar' },
})
export class NotificationFilterSidebarComponent {
  readonly activeFilter = input<NotificationFilter>(NotificationFilter.All);
  readonly counts = input<NotificationCounts>({ all: 0, unread: 0, mentions: 0, tasks: 0 });
  readonly searchQuery = input('');

  readonly filterSelected = output<NotificationFilter>();
  readonly queryChanged = output<string>();

  readonly filters = [
    { label: 'Todas', value: NotificationFilter.All, icon: 'list' },
    { label: 'Sin leer', value: NotificationFilter.Unread, icon: 'eye' },
    { label: 'Menciones', value: NotificationFilter.Mentions, icon: 'at' },
    { label: 'Tareas', value: NotificationFilter.Tasks, icon: 'tasks' },
  ];

  onQueryInput(event: Event): void {
    this.queryChanged.emit((event.target as HTMLInputElement).value);
  }
}
