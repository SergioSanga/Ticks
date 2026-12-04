import { Workspace } from '../../../../models';
import { Component, computed, inject, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { Notification, NotificationFilter } from '../../models/notification.model';
import { NotificationsStore } from '../../store/notifications.store';
import { ButtonComponent } from '../../../../shared/components/button/button.component';
import { BannerComponent } from '../../../../shared/components/banner/banner.component';
import { UserHeaderComponent } from '../../../../shared/components/user-header/user-header.component';
import { WorkspaceRailComponent } from '../../../workspace/components/workspace-rail/workspace-rail.component';
import { ResponsiveSidebarComponent } from '../../../../shared/components/responsive-sidebar/responsive-sidebar.component';
import { NotificationFilterSidebarComponent } from '../../components/notification-filter-sidebar/notification-filter-sidebar.component';
import { NotificationGroupComponent } from '../../components/notification-group/notification-group.component';
import { NotificationPaginationComponent } from '../../components/notification-pagination/notification-pagination.component';
import { NotificationsEmptyComponent } from '../../components/notifications-empty/notifications-empty.component';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import { AuthStore } from '../../../auth/store/auth.store';
import { RailDestination, AvatarColor } from '../../../workspace/models/chat-view.model';
import { RAIL_ITEMS } from '../../../workspace/data/rail-nav';
import { TextUtils } from '../../../../utils';
import { navigateToNotification } from '../../utils/notification-navigation';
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
    ResponsiveSidebarComponent,
    NotificationFilterSidebarComponent,
    NotificationGroupComponent,
    NotificationPaginationComponent,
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
  readonly expandedKeys = this.store.expandedClusterKeySet;
  readonly counts = this.store.counts;
  readonly unreadCount = this.store.unreadCount;
  readonly activeFilter = this.store.activeFilter;
  readonly searchQuery = this.store.searchQuery;
  readonly isLoading = this.store.isLoading;
  readonly error = this.store.error;
  readonly currentPage = this.store.currentPage;
  readonly totalPages = this.store.totalPages;
  readonly totalElements = this.store.totalElements;
  readonly hasNextPage = this.store.hasNextPage;
  readonly hasPreviousPage = this.store.hasPreviousPage;
  readonly hasUnread = computed(() => (this.unreadCount() ?? 0) > 0);

  protected readonly railItems = RAIL_ITEMS;
  protected readonly activeRail = RailDestination.Notifications;

  protected readonly workspaces = computed(() => this.workspaceStore.workspaces());
  protected readonly selectedWorkspaceId = computed(
    () => this.workspaceStore.selectedWorkspace()?.id ?? null
  );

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

  onSearchChanged(query: string): void {
    this.store.setSearchQuery(query);
  }

  onMarkAllRead(): void {
    void this.store.markAllRead();
  }

  onGoToPage(page: number): void {
    this.store.setPage(page);
  }

  onViewNotification(notification: Notification): void {
    if (!notification.read) {
      void this.store.markAsRead(notification.id);
    }
    navigateToNotification(this.router, notification);
  }

  onToggleCluster(key: string): void {
    this.store.toggleCluster(key);
  }

  onMarkGroupRead(ids: readonly string[]): void {
    void this.store.markGroupRead(ids);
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

  protected async onWorkspaceSelected(workspace: Workspace): Promise<void> {
    this.workspaceStore.setSelectedWorkspace(workspace);
    await this.store.loadNotifications();
  }
}
