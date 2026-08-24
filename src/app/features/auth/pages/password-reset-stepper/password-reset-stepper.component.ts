import {
  Component,
  ChangeDetectionStrategy,
  inject,
  signal,
  computed,
  DestroyRef,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { Actions, ofType } from '@ngrx/effects';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { AuthActions } from '../../../../store/actions/auth.actions';
import {
  selectAuthIsLoading,
  selectAuthError,
  selectAuthChallengeToken,
} from '../../../../store/selectors/auth.selectors';
import { CODE_INPUT, FORM_FIELD_NAMES, KEYBOARD_KEYS, PASSWORD } from '../../../../core/constants';
import { FULL_ROUTES } from '../../../../core/constants/routes';
import { StepperComponent, StepperStepDirective } from '../../../../shared/components/stepper';
import { ButtonComponent } from '../../../../shared/components/button';

@Component({
  selector: 'app-password-reset-stepper',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    RouterLink,
    StepperComponent,
    StepperStepDirective,
    ButtonComponent,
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

  readonly isLoading = this.store.selectSignal(selectAuthIsLoading);
  readonly error = this.store.selectSignal(selectAuthError);
  readonly challengeToken = this.store.selectSignal(selectAuthChallengeToken);

  readonly stepLabels = ['Correo', 'Verificar', 'Contraseña'];
  readonly currentStep = signal(1);
  readonly CODE_INPUT = CODE_INPUT;
  readonly FORM_FIELD_NAMES = FORM_FIELD_NAMES;
  readonly showNewPassword = signal(false);
  readonly showConfirmPassword = signal(false);

  readonly codeValues = signal<string[]>(Array(CODE_INPUT.DEFAULT_LENGTH).fill(''));
  readonly codeLength = CODE_INPUT.DEFAULT_LENGTH;

  readonly fullRouteLogin = FULL_ROUTES.LOGIN;

  readonly emailForm: FormGroup = this.fb.group({
    [FORM_FIELD_NAMES.EMAIL]: ['', [Validators.required, Validators.email]],
  });

  readonly passwordForm: FormGroup = this.fb.group({
    [FORM_FIELD_NAMES.NEW_PASSWORD]: [
      '',
      [
        Validators.required,
        Validators.minLength(PASSWORD.MIN_LENGTH),
        Validators.maxLength(PASSWORD.MAX_LENGTH),
      ],
    ],
    [FORM_FIELD_NAMES.CONFIRM_PASSWORD]: ['', [Validators.required]],
  });

  readonly isCodeComplete = computed(() => this.codeValues().every(c => c !== ''));

  constructor() {
    this.actions$
      .pipe(ofType(AuthActions.forgotPasswordSuccess), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.currentStep.set(2);
      });

    this.actions$
      .pipe(ofType(AuthActions.verifyResetCodeSuccess), takeUntilDestroyed(this.destroyRef))
      .subscribe(() => {
        this.currentStep.set(3);
      });
  }

  onEmailSubmit(): void {
    if (this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }

    this.store.dispatch(
      AuthActions.forgotPassword({
        request: { email: this.emailForm.value.email },
      })
    );
  }

  onCodeInput(event: Event, index: number): void {
    const input = event.target as HTMLInputElement;
    const value = input.value.replace(/\D/g, '');

    if (!value) return;

    this.codeValues.update(values => {
      const next = [...values];
      next[index] = value;
      return next;
    });

    if (index < this.codeLength - 1) {
      const next = document.getElementById(`${CODE_INPUT.PREFIX}${index + 1}`);
      next?.focus();
    }

    if (this.isCodeComplete()) {
      setTimeout(() => this.onCodeSubmit(), CODE_INPUT.AUTO_SUBMIT_DELAY_MS);
    }
  }

  onCodeKeydown(event: KeyboardEvent, index: number): void {
    if (event.key === KEYBOARD_KEYS.BACKSPACE) {
      const currentValue = this.codeValues()[index];

      if (!currentValue && index > 0) {
        this.codeValues.update(values => {
          const next = [...values];
          next[index - 1] = '';
          return next;
        });
        const prev = document.getElementById(`${CODE_INPUT.PREFIX}${index - 1}`);
        prev?.focus();
      }
    }
  }

  onCodePaste(event: ClipboardEvent): void {
    event.preventDefault();
    const pasted = event.clipboardData
      ?.getData('text')
      .replace(/\D/g, '')
      .slice(0, this.codeLength);

    if (!pasted) return;

    this.codeValues.update(values => {
      const next = [...values];
      for (let i = 0; i < pasted.length && i < this.codeLength; i++) {
        next[i] = pasted[i];
      }
      return next;
    });

    const nextIndex = Math.min(pasted.length, this.codeLength - 1);
    const next = document.getElementById(`${CODE_INPUT.PREFIX}${nextIndex}`);
    next?.focus();

    if (pasted.length === this.codeLength) {
      setTimeout(() => this.onCodeSubmit(), CODE_INPUT.AUTO_SUBMIT_DELAY_MS);
    }
  }

  onCodeSubmit(): void {
    if (!this.isCodeComplete() || !this.challengeToken()) return;

    this.store.dispatch(
      AuthActions.verifyResetCode({
        request: {
          challengeToken: this.challengeToken()!,
          code: this.codeValues().join(''),
        },
      })
    );
  }

  toggleNewPasswordVisibility(): void {
    this.showNewPassword.update(v => !v);
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword.update(v => !v);
  }

  onPasswordSubmit(): void {
    if (this.passwordForm.invalid || !this.passwordsMatch() || !this.challengeToken()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    this.store.dispatch(
      AuthActions.resetPassword({
        request: {
          challengeToken: this.challengeToken()!,
          newPassword: this.passwordForm.value.newPassword,
        },
      })
    );
  }

  hasError(form: FormGroup, field: string, error: string): boolean {
    const control = form.get(field);
    return control ? control.hasError(error) && control.touched : false;
  }

  passwordsMatch(): boolean {
    return this.passwordForm.value.newPassword === this.passwordForm.value.confirmPassword;
  }
}
