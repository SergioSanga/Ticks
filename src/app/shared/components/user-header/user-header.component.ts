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
import { UserStatus } from '../../../models/user.model';
import { FULL_ROUTES } from '../../../core/constants';
import { Notification } from '../../../features/notifications/models/notification.model';
import { navigateToNotification } from '../../../features/notifications/utils/notification-navigation';
import { NotificationItemComponent } from '../../../features/notifications/components/notification-item/notification-item.component';

@Component({
  selector: 'app-user-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [NotificationItemComponent],
  templateUrl: './user-header.component.html',
  styleUrl: './user-header.component.scss',
})
export class UserHeaderComponent {
  private readonly authStore = inject(AuthStore);
  private readonly presenceService = inject(PresenceService);
  private readonly notificationsStore = inject(NotificationsStore);
  private readonly router = inject(Router);

  private readonly bellRef = viewChild.required<ElementRef<HTMLDetailsElement>>('bellDropdown');

  protected readonly unreadCount = this.notificationsStore.unreadCount;
  protected readonly hasUnread = computed(() => (this.unreadCount() ?? 0) > 0);
  protected readonly badgeLabel = computed(() => {
    const count = this.unreadCount() ?? 0;
    return count > 99 ? '99+' : String(count);
  });
  protected readonly notificationsLoading = this.notificationsStore.isLoading;
  protected readonly latestItems = computed(() => this.notificationsStore.items().slice(0, 10));
  protected readonly isOpen = signal(false);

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

  protected readonly statusLabel = computed(() => {
    const labels: Record<string, string> = {
      [UserStatus.ONLINE]: 'Activo',
      [UserStatus.AWAY]: 'Ausente',
      [UserStatus.OFFLINE]: 'Desconectado',
      [UserStatus.DND]: 'No molestar',
    };
    return labels[this.presenceService.currentStatus()] ?? 'Desconectado';
  });

  protected openSettings(): void {
    void this.router.navigate([FULL_ROUTES.SETTINGS]);
  }

  protected openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }

  protected onBellToggle(event: Event): void {
    const open = (event.target as HTMLDetailsElement).open;
    this.isOpen.set(open);
    if (open) {
      void this.notificationsStore.loadNotifications();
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
}
