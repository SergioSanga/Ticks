import { Component, ChangeDetectionStrategy, DestroyRef, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { timer } from 'rxjs';
import { FULL_ROUTES } from '../../../../core/constants';
import { ButtonComponent } from '../../../../shared/components/button';
import {
  PASSWORDS_MISMATCH,
  passwordsMatchValidator,
} from '../../../../shared/validators/passwords-match.validator';
import { AuthStore } from '../../store/auth.store';

const SUCCESS_REDIRECT_DELAY_MS = 1500;

@Component({
  selector: 'app-change-password',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, ButtonComponent],
  templateUrl: './change-password.component.html',
  styleUrl: './change-password.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ChangePasswordComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authStore = inject(AuthStore);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);

  readonly isLoading = this.authStore.isLoading;
  readonly error = this.authStore.error;

  readonly successMessage = signal<string | null>(null);
  readonly returnUrl = this.resolveReturnUrl(this.route.snapshot.queryParamMap.get('returnUrl'));
  readonly passwordsMismatchError = PASSWORDS_MISMATCH;

  readonly showPassword = signal(false);
  readonly showNewPassword = signal(false);
  readonly showConfirmPassword = signal(false);

  readonly form: FormGroup = this.fb.group(
    {
      currentPassword: ['', Validators.required],
      newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(128)]],
      confirmPassword: ['', Validators.required],
    },
    { validators: passwordsMatchValidator('newPassword', 'confirmPassword') }
  );

  async onSubmit(): Promise<void> {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.successMessage.set(null);

    const succeeded = await this.authStore.changePassword({
      currentPassword: this.form.value.currentPassword,
      newPassword: this.form.value.newPassword,
    });

    if (succeeded) {
      this.form.reset();
      this.successMessage.set('Contraseña actualizada exitosamente');
      timer(SUCCESS_REDIRECT_DELAY_MS)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe(() => void this.router.navigateByUrl(this.returnUrl));
    }
  }

  goBack(): void {
    void this.router.navigateByUrl(this.returnUrl);
  }

  hasError(field: string, error: string): boolean {
    const control = this.form.get(field);
    return control ? control.hasError(error) && control.touched : false;
  }

  isInvalid(field: string): boolean {
    const control = this.form.get(field);
    return control ? control.invalid && control.touched : false;
  }

  togglePasswordVisibility(): void {
    this.showPassword.update(v => !v);
  }

  toggleNewPasswordVisibility(): void {
    this.showNewPassword.update(v => !v);
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword.update(v => !v);
  }

  private resolveReturnUrl(value: string | null): string {
    return value === FULL_ROUTES.PROFILE || value === FULL_ROUTES.SETTINGS
      ? value
      : FULL_ROUTES.WORKSPACE_SELECT;
  }
}
