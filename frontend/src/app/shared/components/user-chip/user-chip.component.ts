import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AuthStore } from '../../../features/auth/store/auth.store';

@Component({
  selector: 'app-user-chip',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './user-chip.component.html',
  styleUrl: './user-chip.component.scss',
})
export class UserChipComponent {
  private readonly authStore = inject(AuthStore);

  readonly userName = computed(() => this.authStore.user()?.name || 'Usuario');

  readonly userInitials = computed(() => {
    const name = this.authStore.user()?.name ?? '';
    return (
      name
        .split(' ')
        .map(part => part.charAt(0).toUpperCase())
        .slice(0, 2)
        .join('') || 'U'
    );
  });

  onLogout(): void {
    void this.authStore.logout();
  }
}
