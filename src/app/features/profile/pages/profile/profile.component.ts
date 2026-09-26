import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../../auth/store/auth.store';
import { UserStatus } from '../../../../models';
import { FORM_FIELD_NAMES, FULL_ROUTES, VALIDATION_ERROR_KEYS } from '../../../../core/constants';

interface ProfileStatusOption {
  readonly value: UserStatus;
  readonly label: string;
  readonly description: string;
}

interface AccountOption {
  readonly id: string;
  readonly label: string;
  readonly description: string;
  readonly icon: string;
  readonly enabled: boolean;
}

const USERNAME_PATTERN = /^[a-zA-Z0-9_-]+$/;
const USERNAME_MIN_LENGTH = 3;
const USERNAME_MAX_LENGTH = 50;

const STATUS_OPTIONS: readonly ProfileStatusOption[] = [
  { value: UserStatus.ONLINE, label: 'Activo', description: 'Disponible para mensajes' },
  { value: UserStatus.AWAY, label: 'Ausente', description: 'Responderé más tarde' },
  { value: UserStatus.OFFLINE, label: 'Invisible', description: 'Aparecer desconectado' },
];

const ACCOUNT_OPTIONS: readonly AccountOption[] = [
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
  selector: 'app-profile',
  standalone: true,
  imports: [ReactiveFormsModule, AvatarComponent, ButtonComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  host: {
    '(document:click)': 'onDocumentClick($event)',
    '(document:keydown.escape)': 'closeStatusMenu()',
  },
})
export class ProfileComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authStore = inject(AuthStore);
  private readonly router = inject(Router);
  private readonly statusDetails = viewChild<ElementRef<HTMLDetailsElement>>('statusDetails');
  private readonly logoutDialog = viewChild<ElementRef<HTMLDialogElement>>('logoutDialog');
  private readonly usernameInput = viewChild<ElementRef<HTMLInputElement>>('usernameInput');

  protected readonly user = this.authStore.user;
  protected readonly isLoading = this.authStore.isLoading;
  protected readonly error = this.authStore.error;
  protected readonly statusOptions = STATUS_OPTIONS;
  protected readonly accountOptions = ACCOUNT_OPTIONS;
  protected readonly formFieldNames = FORM_FIELD_NAMES;
  protected readonly validationKeys = VALIDATION_ERROR_KEYS;
  protected readonly isLoggingOut = this.authStore.isLoading;

  protected readonly editMode = signal(false);
  protected readonly savingUsername = signal(false);

  protected readonly initials = computed(() => {
    const name = this.user()?.name.trim() ?? '';
    const parts = name.split(/\s+/).filter(Boolean);
    const initials = (parts[0]?.charAt(0) ?? '') + (parts[1]?.charAt(0) ?? '');
    return initials || '?';
  });

  protected readonly status = computed(() => this.user()?.status ?? UserStatus.OFFLINE);

  protected readonly currentStatus = computed(
    () => STATUS_OPTIONS.find(option => option.value === this.status()) ?? STATUS_OPTIONS[2]
  );

  protected readonly usernameForm = this.fb.nonNullable.group({
    [FORM_FIELD_NAMES.USERNAME]: [
      '',
      [
        Validators.required,
        Validators.minLength(USERNAME_MIN_LENGTH),
        Validators.maxLength(USERNAME_MAX_LENGTH),
        Validators.pattern(USERNAME_PATTERN),
      ],
    ],
  });

  onEditUsername(): void {
    this.usernameForm.setValue({
      [FORM_FIELD_NAMES.USERNAME]: this.user()?.username ?? '',
    } as never);
    this.authStore.clearError();
    this.editMode.set(true);
    setTimeout(() => this.usernameInput()?.nativeElement.focus());
  }

  onCancelEdit(): void {
    this.editMode.set(false);
    this.usernameForm.reset();
    this.authStore.clearError();
  }

  onSaveUsername(): void {
    if (this.usernameForm.invalid) {
      this.usernameForm.markAllAsTouched();
      return;
    }
    if (this.savingUsername()) {
      return;
    }
    this.savingUsername.set(true);
    const username = this.usernameForm.getRawValue()[FORM_FIELD_NAMES.USERNAME].trim();
    void this.authStore.updateUsername({ username }).then(saved => {
      this.savingUsername.set(false);
      if (saved) {
        this.editMode.set(false);
      }
    });
  }

  onStatusSelect(status: UserStatus): void {
    this.closeStatusMenu();
    if (status === this.status() || this.isLoading()) {
      return;
    }
    void this.authStore.updateStatus({ status });
  }

  protected onAccountSelect(option: AccountOption): void {
    if (!option.enabled) {
      return;
    }
    if (option.id === 'change-password') {
      void this.router.navigate([FULL_ROUTES.CHANGE_PASSWORD], {
        queryParams: { returnUrl: FULL_ROUTES.PROFILE },
      });
    }
  }

  protected goBack(): void {
    void this.router.navigate([FULL_ROUTES.WORKSPACE_LIST]);
  }

  protected openLogoutConfirm(): void {
    this.logoutDialog()?.nativeElement.showModal();
  }

  protected cancelLogout(): void {
    this.logoutDialog()?.nativeElement.close();
  }

  protected confirmLogout(): void {
    if (this.isLoggingOut()) {
      return;
    }
    this.logoutDialog()?.nativeElement.close();
    void this.authStore.logout();
  }

  protected isUnchanged(): boolean {
    const value = this.usernameForm.getRawValue()[FORM_FIELD_NAMES.USERNAME].trim();
    return value === (this.user()?.username ?? '');
  }

  protected onDocumentClick(event: MouseEvent): void {
    const details = this.statusDetails()?.nativeElement;
    if (details?.open && !details.contains(event.target as Node)) {
      this.closeStatusMenu();
    }
  }

  protected hasError(error: string): boolean {
    const control = this.usernameForm.get(FORM_FIELD_NAMES.USERNAME);
    return control ? control.hasError(error) && control.touched : false;
  }

  protected isInvalid(): boolean {
    const control = this.usernameForm.get(FORM_FIELD_NAMES.USERNAME);
    return control ? control.invalid && control.touched : false;
  }

  protected closeStatusMenu(): void {
    this.statusDetails()?.nativeElement.removeAttribute('open');
  }
}
