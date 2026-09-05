import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { WorkspaceFilter } from '../../models/workspace-filter.model';
import { Workspace } from '../../../../models';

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
  readonly workspaces = input<readonly Workspace[]>([]);
  readonly selectedWorkspaceId = input<string | null>(null);

  readonly filterSelected = output<WorkspaceFilter>();
  readonly searchChanged = output<string>();
  readonly createWorkspace = output<void>();
  readonly workspaceSelected = output<Workspace>();

  onFilterClick(filterId: WorkspaceFilter): void {
    this.filterSelected.emit(filterId);
  }

  onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchChanged.emit(value);
  }

  onWorkspaceSelect(event: Event): void {
    const id = (event.target as HTMLSelectElement).value;
    const ws = this.workspaces().find(w => w.id === id);
    if (ws) this.workspaceSelected.emit(ws);
  }
}
