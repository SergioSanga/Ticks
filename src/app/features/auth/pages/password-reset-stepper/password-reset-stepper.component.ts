import { Component, ChangeDetectionStrategy, inject, signal, viewChild, effect, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { MatStepperModule, MatStepper } from '@angular/material/stepper';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { Actions, ofType } from '@ngrx/effects';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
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
  private readonly actions$ = inject(Actions);
  private readonly destroyRef = inject(DestroyRef);

  readonly stepper = viewChild.required<MatStepper>('stepper');

  readonly isLoading = this.store.selectSignal(selectAuthIsLoading);
  readonly error = this.store.selectSignal(selectAuthError);
  readonly challengeToken = this.store.selectSignal(selectAuthChallengeToken);

  readonly codeValues = signal<string[]>(['', '', '', '', '', '']);
  readonly codeLength = 6;
  readonly codeSent = signal(false);
  readonly codeVerified = signal(false);
  readonly passwordDone = signal(false);
  private submitted = false;

  readonly emailForm: FormGroup = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
  });

  readonly passwordForm: FormGroup = this.fb.group({
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(128)]],
    confirmPassword: ['', [Validators.required]],
  }, { validators: this.passwordsMatchValidator });

  readonly showNewPassword = signal(false);
  readonly showConfirmPassword = signal(false);

  constructor() {
    effect(() => {
      if (this.passwordForm.valid && !this.submitted) {
        const pw = this.passwordForm.value;
        if (pw.newPassword && pw.confirmPassword) {
          this.submitted = true;
          this.onPasswordSubmit();
        }
      }
    });

    this.actions$.pipe(
      ofType(AuthActions.forgotPasswordSuccess),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      setTimeout(() => {
        this.stepper()?.next();
      }, 500);
    });

    this.actions$.pipe(
      ofType(AuthActions.verifyResetCodeSuccess),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.codeVerified.set(true);
      setTimeout(() => this.stepper()?.next(), 1000);
    });

    this.actions$.pipe(
      ofType(AuthActions.forgotPasswordFailure),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.codeSent.set(false);
    });

    this.actions$.pipe(
      ofType(AuthActions.verifyResetCodeFailure),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.codeVerified.set(false);
    });

    this.actions$.pipe(
      ofType(AuthActions.resetPasswordFailure),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.submitted = false;
    });

    this.actions$.pipe(
      ofType(AuthActions.resetPasswordSuccess),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.passwordDone.set(true);
    });
  }

  onEmailSubmit(): void {
    if (this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }

    this.codeSent.set(true);
    this.store.dispatch(AuthActions.forgotPassword({
      request: { email: this.emailForm.value.email },
    }));
  }

  onCodeInput(event: Event, index: number): void {
    const input = event.target as HTMLInputElement;
    const value = input.value.replace(/\D/g, '');

    if (!value) {
      input.value = '';
      return;
    }

    this.codeValues.update(values => {
      values[index] = value;
      return [...values];
    });

    input.value = value;

    if (index < this.codeLength - 1) {
      const next = document.getElementById(`code-${index + 1}`);
      next?.focus();
    }

    if (this.codeValues().every(c => c !== '')) {
      setTimeout(() => this.onCodeSubmit(), 100);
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

    if (this.codeValues().every(c => c !== '')) {
      setTimeout(() => this.onCodeSubmit(), 100);
    }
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

  private passwordsMatchValidator(control: AbstractControl): ValidationErrors | null {
    const newPassword = control.get('newPassword')?.value;
    const confirmPassword = control.get('confirmPassword')?.value;
    return newPassword && confirmPassword && newPassword !== confirmPassword
      ? { passwordsMismatch: true }
      : null;
  }
}
