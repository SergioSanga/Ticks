import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NotificationFilter } from '../../models/notification.model';
import { NotificationCounts } from '../../models/notification.model';

@Component({
  selector: 'app-notification-filters',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="notifications__filters">
      @for (f of filters; track f.value) {
        <button
          type="button"
          class="notifications__filter"
          [class.notifications__filter--active]="f.value === activeFilter()"
          (click)="filterSelected.emit(f.value)"
        >
          {{ f.label }}
          <span class="notifications__filter-count">{{ counts()[f.value] }}</span>
        </button>
      }
    </div>
  `,
  styleUrl: './notification-filters.component.scss',
})
export class NotificationFiltersComponent {
  readonly activeFilter = input<NotificationFilter>(NotificationFilter.All);
  readonly counts = input<NotificationCounts>({ all: 0, unread: 0, mentions: 0, tasks: 0 });
  readonly filterSelected = output<NotificationFilter>();

  readonly filters = [
    { label: 'Todas', value: NotificationFilter.All },
    { label: 'Sin leer', value: NotificationFilter.Unread },
    { label: 'Menciones', value: NotificationFilter.Mentions },
    { label: 'Tareas', value: NotificationFilter.Tasks },
  ];
}
