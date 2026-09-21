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
import {
  NavigationComponent,
  NavigationItem,
  NavigationItemColor,
  NavigationItemStatus,
} from '../../../../shared/components/navigation';
import { UserStatus } from '../../../../models';
import { AvatarColor, WorkspaceSummary } from '../../../workspace/models/chat-view.model';
import { ChannelListItem, ChannelSection, DirectMessageItem } from '../../models/chat-view.model';
import { Workspace } from '../../../../models';

const AVATAR_COLOR_TO_NAVIGATION: Record<AvatarColor, NavigationItemColor> = {
  [AvatarColor.Blurple]: 'pulse',
  [AvatarColor.Green]: 'go',
  [AvatarColor.Amber]: 'risk',
  [AvatarColor.Red]: 'danger',
};

const toNavigationStatus = (status: UserStatus): NavigationItemStatus =>
  status as NavigationItemStatus;

const toChannelItem = (channel: ChannelListItem): NavigationItem => ({
  id: channel.id,
  label: channel.name,
  icon: channel.isPrivate ? 'lock' : 'hash',
  badge: channel.unreadCount ?? null,
  unread: !!channel.unreadCount,
  muted: channel.muted,
});

const toDirectMessageItem = (dm: DirectMessageItem): NavigationItem => ({
  id: dm.id,
  label: dm.name,
  initials: dm.initials,
  color: AVATAR_COLOR_TO_NAVIGATION[dm.color],
  status: toNavigationStatus(dm.status),
  badge: dm.unreadCount ?? null,
  unread: !!dm.unreadCount,
});

@Component({
  selector: 'app-channel-sidebar',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NavigationComponent],
  templateUrl: './channel-sidebar.component.html',
  styleUrl: './channel-sidebar.component.scss',
  host: { class: 'sidebar' },
})
export class ChannelSidebarComponent {
  private readonly el = inject(ElementRef);

  readonly workspace = input.required<WorkspaceSummary>();
  readonly sections = input.required<readonly ChannelSection[]>();
  readonly directMessages = input.required<readonly DirectMessageItem[]>();
  readonly activeChannelId = input<string | null>(null);
  readonly searchQuery = input('');
  readonly workspaces = input<readonly Workspace[]>([]);
  readonly selectedWorkspaceId = input<string | null>(null);

  readonly selectChannel = output<string>();
  readonly selectDirectMessage = output<string>();
  readonly addChannel = output<void>();
  readonly addDirectMessage = output<void>();
  readonly searchChanged = output<string>();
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

  onSearchInput(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.searchChanged.emit(value);
  }

  protected readonly navigationSections = computed(() =>
    this.sections().map(section => ({
      title: section.title,
      items: section.channels.map(toChannelItem),
    }))
  );

  protected readonly directMessageItems = computed(() =>
    this.directMessages().map(toDirectMessageItem)
  );
}
