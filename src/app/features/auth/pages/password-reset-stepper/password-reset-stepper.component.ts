import { Component, ChangeDetectionStrategy, inject, signal, viewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatStepperModule, MatStepper } from '@angular/material/stepper';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { AuthActions } from '../../../../store/actions/auth.actions';
import { selectAuthIsLoading, selectAuthError, selectAuthChallengeToken } from '../../../../store/selectors/auth.selectors';

@Component({
  selector: 'app-password-reset-stepper',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatStepperModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    RouterLink,
  ],
  templateUrl: './password-reset-stepper.component.html',
  styleUrl: './password-reset-stepper.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PasswordResetStepperComponent {
  private readonly fb = inject(FormBuilder);
  private readonly store = inject(Store);

  readonly stepper = viewChild.required<MatStepper>('stepper');

  readonly isLoading = this.store.selectSignal(selectAuthIsLoading);
  readonly error = this.store.selectSignal(selectAuthError);
  readonly challengeToken = this.store.selectSignal(selectAuthChallengeToken);

  readonly codeValues = signal<string[]>(['', '', '', '', '', '']);
  readonly codeLength = 6;

  readonly emailForm: FormGroup = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
  });

  readonly passwordForm: FormGroup = this.fb.group({
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(128)]],
    confirmPassword: ['', [Validators.required]],
  });

  readonly showNewPassword = signal(false);
  readonly showConfirmPassword = signal(false);

  onEmailSubmit(): void {
    if (this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }

    this.store.dispatch(AuthActions.forgotPassword({
      request: { email: this.emailForm.value.email },
    }));
  }

  onCodeInput(event: Event, index: number): void {
    const input = event.target as HTMLInputElement;
    const value = input.value.replace(/\D/g, '');

    if (!value) return;

    this.codeValues.update(values => {
      values[index] = value;
      return [...values];
    });

    if (index < this.codeLength - 1) {
      const next = document.getElementById(`code-${index + 1}`);
      next?.focus();
    }
  }

  onCodeKeydown(event: KeyboardEvent, index: number): void {
    if (event.key === 'Backspace') {
      this.codeValues.update(values => {
        values[index] = '';
        return [...values];
      });

      if (index > 0) {
        const prev = document.getElementById(`code-${index - 1}`);
        prev?.focus();
      }
    }

    if (event.key === 'Enter') {
      this.onCodeSubmit();
    }
  }

  onCodePaste(event: ClipboardEvent): void {
    event.preventDefault();
    const data = event.clipboardData?.getData('text').replace(/\D/g, '').slice(0, 6);

    if (!data) return;

    this.codeValues.update(values => {
      for (let i = 0; i < data.length; i++) {
        values[i] = data[i];
      }
      return [...values];
    });

    const nextIndex = Math.min(data.length, this.codeLength - 1);
    const next = document.getElementById(`code-${nextIndex}`);
    next?.focus();
  }

  onCodeSubmit(): void {
    const code = this.codeValues().join('');
    const challengeToken = this.challengeToken();

    if (code.length !== this.codeLength || !challengeToken) return;

    this.store.dispatch(AuthActions.verifyResetCode({
      request: { challengeToken, code },
    }));
  }

  toggleNewPasswordVisibility(): void {
    this.showNewPassword.update(v => !v);
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword.update(v => !v);
  }

  onPasswordSubmit(): void {
    if (this.passwordForm.invalid || !this.passwordsMatch()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    const challengeToken = this.challengeToken();
    if (!challengeToken) return;

    this.store.dispatch(AuthActions.resetPassword({
      request: { challengeToken, newPassword: this.passwordForm.value.newPassword },
    }));
  }

  hasError(form: FormGroup, field: string, error: string): boolean {
    const control = form.get(field);
    return control ? control.hasError(error) && control.touched : false;
  }

  passwordsMatch(): boolean {
    return this.passwordForm.value.newPassword === this.passwordForm.value.confirmPassword;
  }

  readonly emailFormValid = () => this.emailForm.valid;
  readonly codeCompleted = () => this.codeValues().every(c => c !== '');
}
