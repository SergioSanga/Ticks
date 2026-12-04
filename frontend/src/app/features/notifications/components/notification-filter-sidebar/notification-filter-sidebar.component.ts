import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { Workspace } from '../../../../models';
import { WorkspaceSwitcherComponent } from '../../../../shared/components/workspace-switcher/workspace-switcher.component';
import { NotificationCounts, NotificationFilter } from '../../models/notification.model';

@Component({
  selector: 'app-notification-filter-sidebar',
  standalone: true,
  imports: [WorkspaceSwitcherComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './notification-filter-sidebar.component.html',
  styleUrl: './notification-filter-sidebar.component.scss',
  host: { class: 'notification-sidebar' },
})
export class NotificationFilterSidebarComponent {
  readonly workspaces = input<readonly Workspace[]>([]);
  readonly selectedWorkspaceId = input<string | null>(null);
  readonly workspaceSelected = output<Workspace>();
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
