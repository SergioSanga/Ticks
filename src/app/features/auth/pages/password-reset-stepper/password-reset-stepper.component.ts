import { Component, ChangeDetectionStrategy, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CODE_INPUT, FORM_FIELD_NAMES, KEYBOARD_KEYS, PASSWORD } from '../../../../core/constants';
import { FULL_ROUTES } from '../../../../core/constants/routes';
import { StepperComponent, StepperStepDirective } from '../../../../shared/components/stepper';
import { ButtonComponent } from '../../../../shared/components/button';
import {
  PASSWORDS_MISMATCH,
  passwordsMatchValidator,
} from '../../../../shared/validators/passwords-match.validator';
import { AuthStore } from '../../store/auth.store';

@Component({
  selector: 'app-password-reset-stepper',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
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
  private readonly authStore = inject(AuthStore);

  readonly isLoading = this.authStore.isLoading;
  readonly error = this.authStore.error;
  readonly challengeToken = this.authStore.challengeToken;

  readonly stepLabels = ['Correo', 'Verificar', 'Contraseña'];
  readonly currentStep = signal(1);
  readonly CODE_INPUT = CODE_INPUT;
  readonly FORM_FIELD_NAMES = FORM_FIELD_NAMES;
  readonly showNewPassword = signal(false);
  readonly showConfirmPassword = signal(false);
  readonly passwordsMismatchError = PASSWORDS_MISMATCH;

  readonly codeValues = signal<string[]>(Array(CODE_INPUT.DEFAULT_LENGTH).fill(''));
  readonly codeLength = CODE_INPUT.DEFAULT_LENGTH;

  readonly fullRouteLogin = FULL_ROUTES.LOGIN;

  readonly emailForm: FormGroup = this.fb.group({
    [FORM_FIELD_NAMES.EMAIL]: ['', [Validators.required, Validators.email]],
  });

  readonly passwordForm: FormGroup = this.fb.group(
    {
      [FORM_FIELD_NAMES.NEW_PASSWORD]: [
        '',
        [
          Validators.required,
          Validators.minLength(PASSWORD.MIN_LENGTH),
          Validators.maxLength(PASSWORD.MAX_LENGTH),
        ],
      ],
      [FORM_FIELD_NAMES.CONFIRM_PASSWORD]: ['', [Validators.required]],
    },
    {
      validators: passwordsMatchValidator(
        FORM_FIELD_NAMES.NEW_PASSWORD,
        FORM_FIELD_NAMES.CONFIRM_PASSWORD
      ),
    }
  );

  readonly isCodeComplete = computed(() => this.codeValues().every(c => c !== ''));

  async onEmailSubmit(): Promise<void> {
    if (this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }

    const succeeded = await this.authStore.forgotPassword({
      email: this.emailForm.value.email,
    });

    if (succeeded) {
      this.currentStep.set(2);
    }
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

  async onCodeSubmit(): Promise<void> {
    if (!this.isCodeComplete() || !this.challengeToken()) return;

    const succeeded = await this.authStore.verifyResetCode({
      challengeToken: this.challengeToken()!,
      code: this.codeValues().join(''),
    });

    if (succeeded) {
      this.currentStep.set(3);
    }
  }

  toggleNewPasswordVisibility(): void {
    this.showNewPassword.update(v => !v);
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword.update(v => !v);
  }

  async onPasswordSubmit(): Promise<void> {
    if (this.passwordForm.invalid || !this.challengeToken()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    await this.authStore.resetPassword({
      challengeToken: this.challengeToken()!,
      newPassword: this.passwordForm.value.newPassword,
    });
  }

  hasError(form: FormGroup, field: string, error: string): boolean {
    const control = form.get(field);
    return control ? control.hasError(error) && control.touched : false;
  }

  isInvalid(form: FormGroup, field: string): boolean {
    const control = form.get(field);
    return control ? control.invalid && control.touched : false;
  }
}
