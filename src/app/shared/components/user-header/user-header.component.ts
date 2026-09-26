import {
  ChangeDetectionStrategy,
  Component,
  computed,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { Router } from '@angular/router';
import { AuthStore } from '../../../features/auth/store/auth.store';
import { NotificationsStore } from '../../../features/notifications/store/notifications.store';
import { PresenceService } from '../../../core/services/presence.service';
import { ThemeService } from '../../../core/services/theme.service';
import { UserStatus } from '../../../models/user.model';
import { FULL_ROUTES } from '../../../core/constants';
import { Notification } from '../../../features/notifications/models/notification.model';
import { navigateToNotification } from '../../../features/notifications/utils/notification-navigation';
import { NotificationItemComponent } from '../../../features/notifications/components/notification-item/notification-item.component';
import { MenuComponent, MenuItem } from '../menu';

@Component({
  selector: 'app-user-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NotificationItemComponent, MenuComponent],
  templateUrl: './user-header.component.html',
  styleUrl: './user-header.component.scss',
})
export class UserHeaderComponent {
  private readonly authStore = inject(AuthStore);
  private readonly presenceService = inject(PresenceService);
  private readonly notificationsStore = inject(NotificationsStore);
  private readonly router = inject(Router);
  private readonly themeService = inject(ThemeService);

  protected readonly isDark = computed(() => this.themeService.theme() === 'dark');

  private readonly bellRef = viewChild.required<ElementRef<HTMLDetailsElement>>('bellDropdown');

  protected readonly unreadCount = this.notificationsStore.unreadCount;
  protected readonly hasUnread = computed(() => (this.unreadCount() ?? 0) > 0);
  protected readonly badgeLabel = computed(() => {
    const count = this.unreadCount() ?? 0;
    return count > 99 ? '99+' : String(count);
  });
  protected readonly notificationsLoading = this.notificationsStore.isLoadingRecent;
  protected readonly latestItems = this.notificationsStore.latestItems;
  protected readonly isOpen = signal(false);
  protected readonly profileMenuOpen = signal(false);

  protected readonly profileMenuItems = computed<MenuItem[]>(() => [
    { id: 'profile', label: 'Mi perfil', icon: 'user' },
    { id: 'settings', label: 'Configuración', icon: 'settings' },
    { id: 'logout', label: 'Cerrar sesión', tone: 'danger' },
  ]);

  constructor() {
    void this.notificationsStore.loadUnreadCount();
  }

  protected readonly userName = computed(() => this.authStore.user()?.name || 'Usuario');

  protected readonly userInitials = computed(() => {
    const name = this.authStore.user()?.name ?? '';
    return (
      name
        .split(' ')
        .map(p => p.charAt(0).toUpperCase())
        .slice(0, 2)
        .join('') || 'U'
    );
  });

  protected readonly status = computed(
    () => this.authStore.user()?.status ?? this.presenceService.currentStatus()
  );

  protected readonly statusLabel = computed(() => {
    const labels: Record<string, string> = {
      [UserStatus.ONLINE]: 'Activo',
      [UserStatus.AWAY]: 'Ausente',
      [UserStatus.OFFLINE]: 'Desconectado',
      [UserStatus.DND]: 'No molestar',
    };
    return labels[this.status()] ?? 'Desconectado';
  });

  protected openSettings(): void {
    void this.router.navigate([FULL_ROUTES.SETTINGS]);
  }

  protected onBellToggle(event: Event): void {
    const open = (event.target as HTMLDetailsElement).open;
    this.isOpen.set(open);
    if (open) {
      this.profileMenuOpen.set(false);
      void this.notificationsStore.refreshRecent();
    }
  }

  protected onProfileMenuToggle(open: boolean): void {
    this.profileMenuOpen.set(open);
    if (open) {
      this.closeDropdown();
    }
  }

  protected onProfileMenuAction(action: string): void {
    switch (action) {
      case 'profile':
        void this.router.navigate([FULL_ROUTES.PROFILE]);
        return;
      case 'settings':
        void this.router.navigate([FULL_ROUTES.SETTINGS]);
        return;
      case 'logout':
        void this.authStore.logout();
    }
  }

  protected closeDropdown(): void {
    this.isOpen.set(false);
    this.bellRef().nativeElement.removeAttribute('open');
  }

  protected onViewNotification(notification: Notification): void {
    this.closeDropdown();
    if (!notification.read) {
      void this.notificationsStore.markAsRead(notification.id);
    }
    navigateToNotification(this.router, notification);
  }

  protected onMarkAllRead(): void {
    void this.notificationsStore.markAllRead();
  }

  protected openAllNotifications(): void {
    this.closeDropdown();
    void this.router.navigate([FULL_ROUTES.NOTIFICATIONS]);
  }

  protected toggleTheme(event: MouseEvent): void {
    this.themeService.toggle(event);
  }
}
