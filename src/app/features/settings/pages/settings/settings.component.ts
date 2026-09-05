import { ChangeDetectionStrategy, Component, ElementRef, inject, viewChild } from '@angular/core';
import { Router } from '@angular/router';
import { Location } from '@angular/common';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../../auth/store/auth.store';
import { FULL_ROUTES } from '../../../../core/constants';

interface SettingsOption {
  readonly id: string;
  readonly label: string;
  readonly description: string;
  readonly icon: string;
  readonly enabled: boolean;
}

const SETTINGS_OPTIONS: readonly SettingsOption[] = [
  {
    id: 'change-password',
    label: 'Cambiar contraseña',
    description: 'Actualiza tu contraseña de acceso',
    icon: 'lock',
    enabled: true,
  },
  {
    id: 'notifications',
    label: 'Notificaciones',
    description: 'Configura cómo recibir alertas',
    icon: 'bell',
    enabled: false,
  },
  {
    id: 'privacy',
    label: 'Privacidad',
    description: 'Controla quién puede ver tu información',
    icon: 'eye',
    enabled: false,
  },
];

@Component({
  selector: 'app-settings',
  standalone: true,
  imports: [ButtonComponent],
  templateUrl: './settings.component.html',
  styleUrl: './settings.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SettingsComponent {
  private readonly router = inject(Router);
  private readonly location = inject(Location);
  private readonly authStore = inject(AuthStore);
  private readonly logoutDialog = viewChild.required<ElementRef<HTMLDialogElement>>('logoutDialog');

  protected readonly options = SETTINGS_OPTIONS;
  protected readonly isLoggingOut = this.authStore.isLoading;

  protected onOptionSelect(option: SettingsOption): void {
    if (!option.enabled) {
      return;
    }
    if (option.id === 'change-password') {
      void this.router.navigate([FULL_ROUTES.CHANGE_PASSWORD], {
        queryParams: { returnUrl: FULL_ROUTES.SETTINGS },
      });
    }
  }

  protected goBack(): void {
    this.location.back();
  }

  protected openLogoutConfirm(): void {
    this.logoutDialog().nativeElement.showModal();
  }

  protected cancelLogout(): void {
    this.logoutDialog().nativeElement.close();
  }

  protected confirmLogout(): void {
    if (this.isLoggingOut()) {
      return;
    }
    this.logoutDialog().nativeElement.close();
    void this.authStore.logout();
  }
}
