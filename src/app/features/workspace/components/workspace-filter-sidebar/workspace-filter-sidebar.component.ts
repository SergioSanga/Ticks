import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { WorkspaceFilter } from '../../models/workspace-filter.model';

export interface FilterOption {
  readonly id: WorkspaceFilter;
  readonly label: string;
  readonly icon: string;
  readonly count: number;
}

@Component({
  selector: 'app-workspace-filter-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './workspace-filter-sidebar.component.html',
  styleUrl: './workspace-filter-sidebar.component.scss',
  host: { class: 'workspace-sidebar' },
})
export class WorkspaceFilterSidebarComponent {
  readonly workspaceName = input.required<string>();
  readonly workspaceInitial = input.required<string>();
  readonly filters = input.required<readonly FilterOption[]>();
  readonly activeFilter = input.required<WorkspaceFilter>();
  readonly searchQuery = input('');

  readonly filterSelected = output<WorkspaceFilter>();
  readonly searchChanged = output<string>();
  readonly createWorkspace = output<void>();

  onFilterClick(filterId: WorkspaceFilter): void {
    this.filterSelected.emit(filterId);
  }

  onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchChanged.emit(value);
  }
}
