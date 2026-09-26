import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { Workspace } from '../../../models';

@Component({
  selector: 'app-workspace-switcher',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './workspace-switcher.component.html',
  styleUrl: './workspace-switcher.component.scss',
  host: {
    '(document:click)': 'onDocumentClick($event)',
  },
})
export class WorkspaceSwitcherComponent {
  private readonly el = inject(ElementRef<HTMLElement>);

  readonly workspaces = input<readonly Workspace[]>([]);
  readonly selectedWorkspaceId = input<string | null>(null);
  readonly selected = output<Workspace>();

  protected readonly dropdownOpen = signal(false);
  protected readonly activeIndex = signal(-1);

  protected readonly currentName = computed(() => {
    const id = this.selectedWorkspaceId();
    return this.workspaces().find(ws => ws.id === id)?.name ?? '';
  });

  protected readonly currentInitial = computed(
    () => this.currentName().trim().charAt(0).toUpperCase() || 'W'
  );

  protected onDocumentClick(event: MouseEvent): void {
    if (!this.el.nativeElement.contains(event.target as Node)) {
      this.close();
    }
  }

  protected toggle(): void {
    this.dropdownOpen.update(open => !open);
    if (!this.dropdownOpen()) {
      this.activeIndex.set(-1);
    }
  }

  protected choose(workspace: Workspace): void {
    this.close();
    if (workspace.id !== this.selectedWorkspaceId()) {
      this.selected.emit(workspace);
    }
  }

  protected onTriggerKeydown(event: KeyboardEvent): void {
    const isOpen = this.dropdownOpen();
    const list = this.workspaces();
    if (!list.length) return;

    switch (event.key) {
      case 'ArrowDown':
        event.preventDefault();
        if (!isOpen) this.dropdownOpen.set(true);
        this.activeIndex.update(i => (i < list.length - 1 ? i + 1 : 0));
        break;
      case 'ArrowUp':
        event.preventDefault();
        if (!isOpen) {
          this.dropdownOpen.set(true);
          this.activeIndex.set(list.length - 1);
        } else {
          this.activeIndex.update(i => (i > 0 ? i - 1 : list.length - 1));
        }
        break;
      case 'Enter':
      case ' ':
        event.preventDefault();
        if (isOpen && this.activeIndex() >= 0) {
          this.choose(list[this.activeIndex()]);
        } else {
          this.toggle();
        }
        break;
      case 'Escape':
        if (isOpen) {
          event.preventDefault();
          this.close();
        }
        break;
    }
  }

  private close(): void {
    this.dropdownOpen.set(false);
    this.activeIndex.set(-1);
  }
}
