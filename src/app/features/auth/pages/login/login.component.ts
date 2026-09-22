import {
  Component,
  ChangeDetectionStrategy,
  inject,
  signal,
  computed,
  AfterViewInit,
  viewChild,
  ElementRef,
  effect,
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ButtonComponent } from '../../../../shared/components/button';
import { AuthStore } from '../../store/auth.store';
import { AuthService } from '../../services/auth.service';
import { GoogleSignInService } from '../../services/google-sign-in.service';
import { usernameAvailableValidator } from '../../../../shared/validators/username-available.validator';
import {
  PASSWORDS_MISMATCH,
  passwordsMatchValidator,
} from '../../../../shared/validators/passwords-match.validator';

type AuthMode = 'login' | 'register';

const RegisterControl = {
  Name: 'name',
  Username: 'username',
  Email: 'email',
  Password: 'password',
  ConfirmPassword: 'confirmPassword',
} as const;

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink, ButtonComponent],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginComponent implements AfterViewInit {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly authStore = inject(AuthStore);
  private readonly googleSignIn = inject(GoogleSignInService);

  readonly googleButtonRef = viewChild<ElementRef<HTMLDivElement>>('googleButton');
  readonly googleEnabled = this.googleSignIn.enabled;

  readonly isLoading = this.authStore.isLoading;
  readonly error = this.authStore.error;
  readonly mfaChallengeToken = this.authStore.mfaChallengeToken;
  readonly mfaResendCountdown = signal(0);

  constructor() {
    effect(
      onCleanup => {
        if (!this.mfaChallengeToken()) return;
        this.mfaResendCountdown.set(60);
        const timer = setInterval(
          () => this.mfaResendCountdown.update(value => Math.max(0, value - 1)),
          1000
        );
        onCleanup(() => clearInterval(timer));
      },
      { allowSignalWrites: true }
    );
  }

  resendMfa(): void {
    if (this.mfaResendCountdown() > 0 || this.isLoading()) return;
    this.mfaForm.reset();
    void this.authStore.resendMfa();
  }
  readonly mfaForm = this.fb.nonNullable.group({
    code: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
  });

  submitMfa(): void {
    if (this.mfaForm.invalid || this.isLoading()) {
      this.mfaForm.markAllAsTouched();
      return;
    }
    void this.authStore.completeMfa(this.mfaForm.getRawValue().code);
  }

  cancelMfa(): void {
    if (this.isLoading()) return;
    this.authStore.cancelMfa();
    this.mfaForm.reset();
  }

  readonly mode = signal<AuthMode>('login');
  readonly showPassword = signal(false);
  readonly showConfirmPassword = signal(false);
  readonly googleUnavailable = signal(false);

  readonly isLoginMode = computed(() => this.mode() === 'login');
  readonly isRegisterMode = computed(() => this.mode() === 'register');

  readonly passwordsMismatchError = PASSWORDS_MISMATCH;

  readonly loginForm: FormGroup = this.fb.group({
    email: ['', [Validators.required]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    rememberMe: [false],
  });

  readonly registerForm: FormGroup = this.fb.group(
    {
      [RegisterControl.Name]: [
        '',
        [Validators.required, Validators.minLength(2), Validators.maxLength(100)],
      ],
      [RegisterControl.Username]: [
        '',
        [
          Validators.required,
          Validators.minLength(3),
          Validators.maxLength(50),
          Validators.pattern(/^[a-zA-Z0-9_-]+$/),
        ],
        [usernameAvailableValidator(this.authService)],
      ],
      [RegisterControl.Email]: [
        '',
        [Validators.required, Validators.email, Validators.maxLength(255)],
      ],
      [RegisterControl.Password]: [
        '',
        [Validators.required, Validators.minLength(8), Validators.maxLength(128)],
      ],
      [RegisterControl.ConfirmPassword]: ['', [Validators.required]],
    },
    {
      validators: passwordsMatchValidator(
        RegisterControl.Password,
        RegisterControl.ConfirmPassword
      ),
    }
  );

  private readonly usernameStatus = toSignal(
    this.registerForm.get(RegisterControl.Username)!.statusChanges,
    { initialValue: this.registerForm.get(RegisterControl.Username)!.status }
  );
  readonly checkingUsername = computed(() => this.usernameStatus() === 'PENDING');

  get activeForm(): FormGroup {
    return this.isLoginMode() ? this.loginForm : this.registerForm;
  }

  setMode(mode: AuthMode): void {
    this.mode.set(mode);
    this.authStore.clearError();
    this.renderGoogleButton();
  }

  togglePasswordVisibility(): void {
    this.showPassword.update(v => !v);
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword.update(v => !v);
  }

  onSubmit(): void {
    if (this.isLoading() || !this.activeForm.valid) {
      this.activeForm.markAllAsTouched();
      return;
    }

    if (this.isLoginMode()) {
      const { email, password, rememberMe } = this.loginForm.value;
      void this.authStore.login({ email, password }, rememberMe);
    } else {
      const { name, username, email, password } = this.registerForm.value;
      void this.authStore.register({ name, username, email, password });
    }
  }

  onSocialLogin(idToken: string): void {
    if (this.isLoading() || this.mfaChallengeToken()) return;
    void this.authStore.socialLogin(
      idToken,
      this.isRegisterMode() ? true : this.loginForm.value.rememberMe
    );
  }

  ngAfterViewInit(): void {
    this.renderGoogleButton();
  }

  renderGoogleButton(): void {
    this.googleUnavailable.set(false);
    const container = this.googleButtonRef()?.nativeElement;
    if (!container) {
      return;
    }
    this.googleSignIn.renderButton(
      container,
      idToken => this.onSocialLogin(idToken),
      () => this.googleUnavailable.set(true),
      this.mode()
    );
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
