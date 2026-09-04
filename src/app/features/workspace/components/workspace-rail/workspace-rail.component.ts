import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AvatarComponent } from '../avatar/avatar.component';
import { UserStatus } from '../../../../models';
import { NotificationsStore } from '../../../notifications/store/notifications.store';
import {
  MemberAvatar,
  RailDestination,
  RailItem,
  WorkspaceSummary,
} from '../../models/chat-view.model';

@Component({
  selector: 'app-workspace-rail',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [AvatarComponent, RouterLink, RouterLinkActive],
  templateUrl: './workspace-rail.component.html',
  styleUrl: './workspace-rail.component.scss',
  host: { class: 'rail' },
})
export class WorkspaceRailComponent {
  readonly workspace = input.required<WorkspaceSummary>();
  readonly items = input.required<readonly RailItem[]>();
  readonly activeId = input.required<RailDestination>();
  readonly profile = input.required<MemberAvatar>();
  readonly profileStatus = input<UserStatus | null>(null);

  readonly openProfile = output<void>();

  private readonly notificationsStore = inject(NotificationsStore);

  protected readonly unreadCount = this.notificationsStore.unreadCount;

  constructor() {
    void this.notificationsStore.loadUnreadCount();
  }

  protected badgeFor(item: RailItem): number | undefined {
    if (item.badge !== undefined) {
      return item.badge;
    }
    if (item.id === RailDestination.Notifications && (this.unreadCount() ?? 0) > 0) {
      return this.unreadCount() ?? undefined;
    }
    return undefined;
  }
}
