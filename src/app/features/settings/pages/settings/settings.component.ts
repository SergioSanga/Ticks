import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  viewChild,
  signal,
  OnInit,
} from '@angular/core';
import { firstValueFrom } from 'rxjs';
import { AuthService } from '../../../auth/services/auth.service';
import { Router } from '@angular/router';
import { Location } from '@angular/common';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../../auth/store/auth.store';
import { FULL_ROUTES } from '../../../../core/constants';
import { I18nService, Language } from '../../../../core/services/i18n.service';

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
    enabled: true,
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
export class SettingsComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly i18n = inject(I18nService);
  protected readonly currentLanguage = this.i18n.currentLanguage;
  protected readonly mfaEnabled = signal(false);
  protected readonly mfaLoading = signal(true);
  protected readonly mfaReady = signal(false);
  protected readonly mfaError = signal<string | null>(null);

  async ngOnInit(): Promise<void> {
    try {
      const status = await firstValueFrom(this.authService.getMfaStatus());
      this.mfaEnabled.set(status.enabled);
      this.mfaReady.set(true);
    } catch {
      this.mfaError.set('No pudimos cargar la verificación en dos pasos.');
    } finally {
      this.mfaLoading.set(false);
    }
  }

  protected async toggleMfa(event: Event): Promise<void> {
    const toggle = event.target as HTMLInputElement;
    toggle.checked = this.mfaEnabled();
    if (this.mfaLoading() || !this.mfaReady()) return;
    this.mfaLoading.set(true);
    this.mfaError.set(null);
    try {
      await firstValueFrom(this.authService.setMfaEnabled(!this.mfaEnabled()));
      this.mfaEnabled.update(enabled => !enabled);
    } catch {
      this.mfaError.set('No pudimos actualizar la verificación en dos pasos.');
    } finally {
      this.mfaLoading.set(false);
    }
  }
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
    } else if (option.id === 'notifications') {
      void this.router.navigate([FULL_ROUTES.SETTINGS_NOTIFICATIONS]);
    }
  }

  protected onLanguageSelect(lang: Language): void {
    this.i18n.setLanguage(lang);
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
