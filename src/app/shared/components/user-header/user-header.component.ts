import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AuthStore } from '../../../features/auth/store/auth.store';
import { NotificationsStore } from '../../../features/notifications/store/notifications.store';
import { PresenceService } from '../../../core/services/presence.service';
import { UserStatus } from '../../../models/user.model';
import { FULL_ROUTES } from '../../../core/constants';

@Component({
  selector: 'app-user-header',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './user-header.component.html',
  styleUrl: './user-header.component.scss',
})
export class UserHeaderComponent {
  private readonly authStore = inject(AuthStore);
  private readonly presenceService = inject(PresenceService);
  private readonly notificationsStore = inject(NotificationsStore);
  private readonly router = inject(Router);

  protected readonly unreadCount = this.notificationsStore.unreadCount;
  protected readonly hasUnread = computed(() => (this.unreadCount() ?? 0) > 0);
  protected readonly badgeLabel = computed(() => {
    const count = this.unreadCount() ?? 0;
    return count > 99 ? '99+' : String(count);
  });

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

  protected openNotifications(): void {
    void this.router.navigate([FULL_ROUTES.NOTIFICATIONS]);
  }

  protected openProfile(): void {
    void this.router.navigate([FULL_ROUTES.PROFILE]);
  }
}
