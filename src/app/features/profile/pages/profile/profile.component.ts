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
import { AvatarComponent } from '../../../workspace/components/avatar/avatar.component';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../../auth/store/auth.store';
import { UserStatus } from '../../../../models';

interface ProfileStatusOption {
  readonly value: UserStatus;
  readonly label: string;
  readonly description: string;
}

const USERNAME_PATTERN = /^[a-zA-Z0-9_-]+$/;

const STATUS_OPTIONS: readonly ProfileStatusOption[] = [
  { value: UserStatus.ONLINE, label: 'Activo', description: 'Disponible para mensajes' },
  { value: UserStatus.AWAY, label: 'Ausente', description: 'Responderé más tarde' },
  { value: UserStatus.OFFLINE, label: 'Invisible', description: 'Aparecer desconectado' },
];

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [ReactiveFormsModule, AvatarComponent, ButtonComponent],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProfileComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authStore = inject(AuthStore);
  private readonly statusDetails = viewChild<ElementRef<HTMLDetailsElement>>('statusDetails');

  protected readonly user = this.authStore.user;
  protected readonly isLoading = this.authStore.isLoading;
  protected readonly error = this.authStore.error;
  protected readonly statusOptions = STATUS_OPTIONS;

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
    username: [
      '',
      [
        Validators.required,
        Validators.minLength(3),
        Validators.maxLength(50),
        Validators.pattern(USERNAME_PATTERN),
      ],
    ],
  });

  onEditUsername(): void {
    this.usernameForm.setValue({ username: this.user()?.username ?? '' });
    this.authStore.clearError();
    this.editMode.set(true);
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
    const request = { username: this.usernameForm.getRawValue().username.trim() };
    void this.authStore.updateUsername(request).then(saved => {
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

  protected hasError(error: string): boolean {
    const control = this.usernameForm.get('username');
    return control ? control.hasError(error) && control.touched : false;
  }

  protected isInvalid(): boolean {
    const control = this.usernameForm.get('username');
    return control ? control.invalid && control.touched : false;
  }

  private closeStatusMenu(): void {
    this.statusDetails()?.nativeElement.removeAttribute('open');
  }
}
