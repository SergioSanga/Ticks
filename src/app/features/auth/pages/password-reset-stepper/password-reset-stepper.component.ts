import {
  Component,
  ChangeDetectionStrategy,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  computed,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { interval, take } from 'rxjs';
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
  private readonly destroyRef = inject(DestroyRef);
  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef);

  readonly isLoading = this.authStore.isLoading;
  readonly error = this.authStore.error;
  readonly challengeToken = this.authStore.challengeToken;

  readonly stepLabels = ['Correo', 'Verificar', 'Contraseña'];
  readonly currentStep = signal(1);
  readonly completed = signal(false);
  readonly resendCountdown = signal(0);
  readonly PASSWORD = PASSWORD;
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

  readonly isCodeComplete = computed(() => this.codeValues().every(c => /^\d$/.test(c)));

  constructor() {
    this.authStore.clearError();
  }

  async onEmailSubmit(): Promise<void> {
    if (this.isLoading() || this.resendCountdown() > 0) return;
    this.emailForm.get(FORM_FIELD_NAMES.EMAIL)?.setValue(this.emailForm.value.email.trim());
    if (this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }

    const succeeded = await this.authStore.forgotPassword({
      email: this.emailForm.value.email,
    });

    if (succeeded) {
      this.codeValues.set(Array(this.codeLength).fill(''));
      this.currentStep.set(2);
      this.resendCountdown.set(60);
      interval(1000)
        .pipe(take(60), takeUntilDestroyed(this.destroyRef))
        .subscribe(elapsed => {
          this.resendCountdown.set(59 - elapsed);
        });
    }
  }

  changeEmail(): void {
    if (this.isLoading()) return;
    this.authStore.clearError();
    this.codeValues.set(Array(this.codeLength).fill(''));
    this.currentStep.set(1);
  }

  onCodeInput(event: Event, index: number): void {
    const input = event.target as HTMLInputElement;
    const value = input.value.replace(/\D/g, '').slice(0, this.codeLength - index);
    input.value = value.slice(0, 1);

    this.codeValues.update(values => {
      const next = [...values];
      next[index] = '';
      [...value].forEach((digit, offset) => (next[index + offset] = digit));
      return next;
    });

    if (value) {
      this.focusCode(Math.min(index + value.length, this.codeLength - 1));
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
        event.preventDefault();
        this.focusCode(index - 1);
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
      const next: string[] = Array(values.length).fill('');
      for (let i = 0; i < pasted.length && i < this.codeLength; i++) {
        next[i] = pasted[i];
      }
      return next;
    });

    const nextIndex = Math.min(pasted.length, this.codeLength - 1);
    this.focusCode(nextIndex);
  }

  private focusCode(index: number): void {
    this.element.nativeElement
      .querySelector<HTMLInputElement>(`#${CODE_INPUT.PREFIX}${index}`)
      ?.focus();
  }

  async onCodeSubmit(): Promise<void> {
    if (
      this.isLoading() ||
      this.currentStep() !== 2 ||
      !this.isCodeComplete() ||
      !this.challengeToken()
    )
      return;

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
    if (this.isLoading() || this.completed()) return;
    if (this.passwordForm.invalid || !this.challengeToken()) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    const succeeded = await this.authStore.resetPassword({
      challengeToken: this.challengeToken()!,
      newPassword: this.passwordForm.value.newPassword,
    });
    if (succeeded) {
      this.completed.set(true);
      this.passwordForm.reset();
    }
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
