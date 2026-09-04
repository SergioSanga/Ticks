import { Component, computed, inject, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import {
  Notification,
  NotificationFilter,
  NotificationType,
} from '../../models/notification.model';
import { NotificationsStore } from '../../store/notifications.store';
import { ButtonComponent } from '../../../../shared/components/button/button.component';
import { BannerComponent } from '../../../../shared/components/banner/banner.component';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { NotificationFiltersComponent } from '../../components/notification-filters/notification-filters.component';
import { NotificationGroupComponent } from '../../components/notification-group/notification-group.component';
import { NotificationsEmptyComponent } from '../../components/notifications-empty/notifications-empty.component';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { AuthStore } from '../../../auth/store/auth.store';
import { RailDestination, AvatarColor } from '../../../workspace/models/chat-view.model';
import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';
import { TextUtils } from '../../../../utils';
import { FULL_ROUTES } from '../../../../core/constants';

@Component({
  selector: 'app-notifications',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    CommonModule,
    ButtonComponent,
    BannerComponent,
    UserHeaderComponent,
    WorkspaceRailComponent,
    NotificationFiltersComponent,
    NotificationGroupComponent,
    NotificationsEmptyComponent,
  ],
  templateUrl: './notifications.component.html',
  styleUrl: './notifications.component.scss',
})
export class NotificationsComponent implements OnInit {
  private readonly router = inject(Router);
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly authStore = inject(AuthStore);
  private readonly store = inject(NotificationsStore);

  readonly items = this.store.groupedItems;
  readonly counts = this.store.counts;
  readonly unreadCount = this.store.unreadCount;
  readonly activeFilter = this.store.activeFilter;
  readonly isLoading = this.store.isLoading;
  readonly error = this.store.error;
  readonly hasUnread = computed(() => (this.unreadCount() ?? 0) > 0);

  protected readonly railItems = RAIL_ITEMS;
  protected readonly activeRail = RailDestination.Notifications;

  protected readonly railWorkspace = computed(() => {
    const ws = this.workspaceStore.selectedWorkspace();
    const name = ws?.name ?? '';
    return {
      name,
      initial: name.trim().charAt(0).toUpperCase() || 'W',
      memberCount: ws?.memberCount ?? 0,
    };
  });

  protected readonly profile = computed(() => ({
    initials: TextUtils.initialsOf(this.authStore.user()?.name ?? ''),
    color: AvatarColor.Blurple,
  }));

  ngOnInit(): void {
    void this.workspaceStore.loadWorkspaces();
    void this.store.loadNotifications();
  }

  protected openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }

  onFilterSelected(filter: NotificationFilter): void {
    this.store.setFilter(filter);
  }

  onMarkAllRead(): void {
    void this.store.markAllRead();
  }

  onViewNotification(notification: Notification): void {
    if (!notification.read) {
      void this.store.markAsRead(notification.id);
    }

    if (
      notification.type === NotificationType.Task ||
      notification.type === NotificationType.TaskUpdate
    ) {
      void this.router.navigate([FULL_ROUTES.TASKS]);
      return;
    }

    if (notification.type === NotificationType.Dm && notification.conversationId) {
      const queryParams: Record<string, string> = {
        conversationId: notification.conversationId,
      };
      if (notification.linkId) {
        queryParams['messageId'] = notification.linkId;
      }
      void this.router.navigate([FULL_ROUTES.MESSAGES], { queryParams });
      return;
    }

    const channelId = notification.channel ?? notification.conversationId;
    if (channelId) {
      const queryParams: Record<string, string> = { channelId };
      if (notification.linkType === 'MESSAGE' && notification.linkId) {
        queryParams['messageId'] = notification.linkId;
      }
      void this.router.navigate([FULL_ROUTES.MESSAGES], { queryParams });
      return;
    }

    void this.router.navigate([FULL_ROUTES.MESSAGES]);
  }

  emptyTitle(): string {
    if (this.activeFilter() === NotificationFilter.Unread) return '¡Todo al día!';
    if (this.activeFilter() === NotificationFilter.Mentions) return 'Sin menciones';
    if (this.activeFilter() === NotificationFilter.Tasks) return 'Sin tareas';
    return 'Sin notificaciones';
  }

  emptyDesc(): string {
    if (this.activeFilter() === NotificationFilter.Unread)
      return 'No tienes notificaciones sin leer.';
    if (this.activeFilter() === NotificationFilter.Mentions) return 'Nadie te ha mencionado aún.';
    if (this.activeFilter() === NotificationFilter.Tasks) return 'No tienes tareas asignadas.';
    return 'No tienes notificaciones en esta categoría.';
  }
}
