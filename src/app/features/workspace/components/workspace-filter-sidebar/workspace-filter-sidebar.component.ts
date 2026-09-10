import {
  ChangeDetectionStrategy,
  Component,
  computed,
  ElementRef,
  HostListener,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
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
  private readonly el = inject(ElementRef);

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

  protected readonly dropdownOpen = signal(false);
  protected readonly activeIndex = signal(-1);

  protected readonly currentWorkspaceName = computed(() => {
    const id = this.selectedWorkspaceId();
    return this.workspaces().find(w => w.id === id)?.name ?? '';
  });

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (!this.el.nativeElement.contains(target)) {
      this.dropdownOpen.set(false);
      this.activeIndex.set(-1);
    }
  }

  toggleDropdown(): void {
    this.dropdownOpen.update(v => !v);
    if (!this.dropdownOpen()) {
      this.activeIndex.set(-1);
    }
  }

  onWorkspaceOptionClick(ws: Workspace): void {
    this.dropdownOpen.set(false);
    this.activeIndex.set(-1);
    this.workspaceSelected.emit(ws);
  }

  onTriggerKeydown(event: KeyboardEvent): void {
    const isOpen = this.dropdownOpen();
    const ws = this.workspaces();

    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        if (!isOpen) {
          this.dropdownOpen.set(true);
        }
        this.activeIndex.update(i => (i < ws.length - 1 ? i + 1 : 0));
        break;
      case 'ArrowUp':
        event.preventDefault();
        if (!isOpen) {
          this.dropdownOpen.set(true);
          this.activeIndex.set(ws.length - 1);
        } else {
          this.activeIndex.update(i => (i > 0 ? i - 1 : ws.length - 1));
        }
        break;
      case 'Enter':
      case ' ':
        event.preventDefault();
        if (isOpen && this.activeIndex() >= 0) {
          this.onWorkspaceOptionClick(ws[this.activeIndex()]);
        } else {
          this.toggleDropdown();
        }
        break;
      case 'Escape':
        if (isOpen) {
          event.preventDefault();
          this.dropdownOpen.set(false);
          this.activeIndex.set(-1);
        }
        break;
    }
  }

  onFilterClick(filterId: WorkspaceFilter): void {
    this.filterSelected.emit(filterId);
  }

  onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchChanged.emit(value);
  }
}
