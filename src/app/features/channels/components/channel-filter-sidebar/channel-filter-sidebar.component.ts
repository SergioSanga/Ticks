import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ChannelFilter } from '../../models/channel.model';
import { Workspace } from '../../../../models';

export interface FilterOption {
  readonly id: ChannelFilter;
  readonly label: string;
  readonly icon: string;
  readonly count: number;
}

@Component({
  selector: 'app-channel-filter-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './channel-filter-sidebar.component.html',
  styleUrl: './channel-filter-sidebar.component.scss',
  host: { class: 'channel-sidebar' },
})
export class ChannelFilterSidebarComponent {
  readonly workspaceName = input.required<string>();
  readonly workspaceInitial = input.required<string>();
  readonly filters = input.required<readonly FilterOption[]>();
  readonly activeFilter = input.required<ChannelFilter>();
  readonly searchQuery = input('');
  readonly workspaces = input<readonly Workspace[]>([]);
  readonly selectedWorkspaceId = input<string | null>(null);

  readonly filterSelected = output<ChannelFilter>();
  readonly searchChanged = output<string>();
  readonly createChannel = output<void>();
  readonly workspaceSelected = output<Workspace>();

  onFilterClick(filterId: ChannelFilter): void {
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
