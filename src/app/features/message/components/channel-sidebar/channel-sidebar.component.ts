import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import {
  NavigationComponent,
  NavigationItem,
  NavigationItemColor,
  NavigationItemStatus,
} from '../../../../shared/components/navigation';
import { UserStatus } from '../../../../models';
import { AvatarColor, WorkspaceSummary } from '../../../workspace/models/chat-view.model';
import { ChannelListItem, ChannelSection, DirectMessageItem } from '../../models/chat-view.model';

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
  readonly workspace = input.required<WorkspaceSummary>();
  readonly sections = input.required<readonly ChannelSection[]>();
  readonly directMessages = input.required<readonly DirectMessageItem[]>();
  readonly activeChannelId = input<string | null>(null);

  readonly selectChannel = output<string>();
  readonly selectDirectMessage = output<string>();
  readonly addChannel = output<void>();
  readonly addDirectMessage = output<void>();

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
