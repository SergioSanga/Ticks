import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { ChannelFilter } from '../../models/channel.model';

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

  readonly filterSelected = output<ChannelFilter>();
  readonly searchChanged = output<string>();
  readonly createChannel = output<void>();

  onFilterClick(filterId: ChannelFilter): void {
    this.filterSelected.emit(filterId);
  }

  onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchChanged.emit(value);
  }
}
