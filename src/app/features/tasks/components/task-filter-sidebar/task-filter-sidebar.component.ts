import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TaskFilter } from '../../models/task.model';

@Component({
  selector: 'app-task-filter-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './task-filter-sidebar.component.html',
  styleUrl: './task-filter-sidebar.component.scss',
  host: { class: 'task-sidebar' },
})
export class TaskFilterSidebarComponent {
  readonly workspaceName = input.required<string>();
  readonly workspaceInitial = input.required<string>();
  readonly activeFilter = input.required<TaskFilter>();
  readonly searchQuery = input('');
  readonly counts = input.required<Record<TaskFilter, number>>();

  readonly filterSelected = output<TaskFilter>();
  readonly searchChanged = output<string>();
  readonly createTask = output<void>();

  onFilterClick(filterId: TaskFilter): void {
    this.filterSelected.emit(filterId);
  }

  onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchChanged.emit(value);
  }
}
